package br.com.artevidros.business.propostas.assinatura;

import java.time.OffsetDateTime;

/** Assinatura exibida ao Administrador. Não leva IP, aparelho nem hash do documento. */
public record AssinaturaDTO(OffsetDateTime assinadoEm, String assinadoEmTexto, String assinadoPor,
        String codigoVerificacao, String imagemPng) {}
