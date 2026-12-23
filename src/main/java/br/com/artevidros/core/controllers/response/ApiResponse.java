package br.com.artevidros.core.controllers.response;

import java.util.List;

/** Envelope único das respostas da API. */
public record ApiResponse<T>(boolean sucesso, String mensagem, T dados, List<String> erros) {

    public static <T> ApiResponse<T> ok(T dados) {
        return new ApiResponse<>(true, "Operação realizada com sucesso", dados, null);
    }

    public static <T> ApiResponse<T> criado(T dados) {
        return new ApiResponse<>(true, "Recurso criado com sucesso", dados, null);
    }

    public static <T> ApiResponse<T> erro(String mensagem) {
        return erro(mensagem, List.of(mensagem));
    }

    public static <T> ApiResponse<T> erro(String mensagem, List<String> erros) {
        return new ApiResponse<>(false, mensagem, null, erros);
    }
}
