package br.com.artevidros.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Habilita a execução assíncrona (pedido de recuperação de senha, HU-03). */
@Configuration
@EnableAsync
public class AsyncConfig {}
