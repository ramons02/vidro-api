-- HU-35: contato de privacidade da vidracaria (opcional), exibido no aviso dos PDFs entregues ao cliente.
-- Guardado cifrado por campo, como telefone e e-mail (LGPD); sem carga inicial.
ALTER TABLE dados_vidracaria ADD COLUMN contato_privacidade TEXT;
