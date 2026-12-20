package com.example.ColabManager.exception;

import com.example.ColabManager.controller.CargoController;
import com.example.ColabManager.controller.FuncionarioController;
import com.example.ColabManager.service.CargoService;
import com.example.ColabManager.service.FuncionarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Sobe só a camada web, com os services simulados: não precisa de banco
@WebMvcTest({CargoController.class, FuncionarioController.class})
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CargoService cargoService;

    @MockitoBean
    private FuncionarioService funcionarioService;

    @Test
    void jsonMalformadoDevolve400() throws Exception {
        mockMvc.perform(post("/cargos").contentType(MediaType.APPLICATION_JSON).content("{\"nome\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Corpo da requisição inválido ou ausente"));
    }

    @Test
    void nivelDeCargoInexistenteDevolve400() throws Exception {
        mockMvc.perform(post("/cargos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Analista\", \"nivel\": \"NAO_EXISTE\", \"descricao\": \"Teste\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Corpo da requisição inválido ou ausente"));
    }

    @Test
    void idNaoNumericoDevolve400() throws Exception {
        mockMvc.perform(get("/cargos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Valor inválido para o parâmetro: id"));
    }

    @Test
    void statusDeFuncionarioInexistenteDevolve400() throws Exception {
        mockMvc.perform(get("/funcionarios/status/NAO_EXISTE"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Valor inválido para o parâmetro: status"));
    }

    @Test
    void erroNaoPrevistoDevolve500SemDetalheEVaiParaOLog(CapturedOutput log) throws Exception {
        when(cargoService.findAll()).thenThrow(new IllegalStateException("detalhe interno"));

        mockMvc.perform(get("/cargos"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Erro interno do servidor"));

        assertThat(log).contains("IllegalStateException", "detalhe interno");
    }

    @Test
    void naoEncontradoContinuaDevolvendo404() throws Exception {
        when(cargoService.findById(99L)).thenThrow(new ResourceNotFoundException("Cargo não encontrado com ID: 99"));

        mockMvc.perform(get("/cargos/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Cargo não encontrado com ID: 99"));
    }

    @Test
    void campoObrigatorioVazioContinuaDevolvendo400PorCampo() throws Exception {
        mockMvc.perform(post("/cargos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.nome").value("Nome do cargo é obrigatório"));
    }
}
