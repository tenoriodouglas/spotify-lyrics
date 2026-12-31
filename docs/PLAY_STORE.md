# Publicar na Play Store (teste interno)

O primeiro envio é manual, porque a API da Play só aceita apps que já tenham um arquivo enviado. Depois disso, cada
push na `main` envia uma nova versão ao teste interno.

## 1. Assinatura

Em *Settings → Secrets and variables → Actions*, cadastre `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e
`KEY_PASSWORD`. Para criar uma chave nova (guarde o arquivo e a senha em local seguro):

```bash
keytool -genkeypair -v -keystore upload-keystore.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

## 2. Primeiro envio (manual)

1. *Actions → Android CI/CD → Run workflow* na `main`. Baixe o artefato `auravox-lyrics-release-aab` e descompacte.
2. No Play Console, crie o app e abra *Testar e lançar → Teste interno → Criar nova versão*.
3. Envie o `app-release.aab`, lance e adicione os e-mails dos testadores.
4. Em *Configurações avançadas → Formatos*, adicione **Android Auto**.

## 3. Spotify

No painel do Spotify, cadastre o pacote `com.auravox.lyrics` com o SHA-1 da **chave de assinatura do app** (Play
Console → *Integridade do app*). A Play assina o app de novo, então não use o SHA-1 da chave de upload.

Ela pode usar mais de uma chave. Se o Spotify recusar o app, cadastre todos os SHA-1 mostrados na tela de erro do app.

## 4. Envio automático

1. No Google Cloud, ative a **Google Play Android Developer API** e crie uma conta de serviço com chave JSON. Uma conta
   de serviço já usada em outro app da mesma conta também serve.
2. No Play Console, em *Usuários e permissões*, convide o e-mail dela com permissão para lançar em faixas de teste neste
   app.
3. Cadastre o JSON inteiro no secret `PLAY_SERVICE_ACCOUNT_JSON`.

Se a Play responder que só aceita rascunhos (*draft app*), crie a variável de repositório `PLAY_RELEASE_STATUS` com o
valor `draft` e lance pelo Console. Apague-a quando a configuração do app estiver completa.

## 5. No carro

Instale pelo link de teste interno, abra o app no celular uma vez e conecte ao carro. Se ele não aparecer, veja
*Configurações do Android Auto → Personalizar tela de início*.
