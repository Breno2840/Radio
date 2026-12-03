# Radio — catálogo remoto protegido

Esta pasta contém a primeira base do backend. O aplicativo consulta o Cloudflare Worker; o Worker consulta o Supabase usando uma chave administrativa guardada como secret no Cloudflare.

## O que esta estrutura protege

- O repositório público não contém a lista real nem credenciais.
- A tabela Supabase tem RLS ativado e não concede leitura a clientes anônimos/autenticados.
- A chave `service_role` existe somente como secret do Worker.
- O Worker expõe apenas o endpoint de catálogo e os campos necessários.
- O endpoint aplica limite de requisições por IP.
- As respostas não são armazenadas em cache.

## Limitação importante

Como a reprodução é direta e não existe proxy de áudio, o endereço do stream precisa ser entregue ao Android. Portanto, alguém pode extraí-lo do tráfego ou do próprio dispositivo. Esta arquitetura protege o banco, as credenciais e a lista contra exposição casual, mas não torna os URLs de streaming secretos. Não coloque uma chave fixa dentro do APK: ela pode ser extraída e não autentica com segurança um aplicativo público.

## Configuração (ainda exige ações na sua conta)

1. Crie um projeto Supabase.
2. Execute `supabase/schema.sql` no SQL Editor.
3. Cadastre as dez rádios de teste na tabela `stations`.
4. Crie um Worker no Cloudflare usando `worker/src/index.js`.
5. Configure o rate-limit binding conforme `worker/wrangler.toml.example`.
6. Cadastre `SUPABASE_URL` e `SUPABASE_SERVICE_ROLE_KEY` como secrets do Worker.
7. Publique o Worker e teste `GET /v1/stations`.

Não publique a chave `service_role`, nem em issues, prints, arquivos de configuração ou no APK.

## Próxima etapa Android

Integrar a URL do Worker ao app, usar timeout e cache local da última lista válida, habilitar R8/minificação no release e remover logs que possam imprimir URLs. A integração deve ser feita depois de confirmar a URL pública do Worker.
