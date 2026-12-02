# Assistente de IA do TecladoBeta

O teclado agora possui um agente de escrita integrado ao Firebase AI Logic. Ele aparece na gaveta **Ferramentas** com o ícone de brilho e trabalha somente quando o usuário toca em uma ação.

## Ações disponíveis

- Corrigir ortografia e gramática.
- Melhorar clareza e organização.
- Reescrever em tom formal.
- Reescrever em tom casual.
- Resumir.
- Traduzir para inglês americano.
- Traduzir para português brasileiro.

O resultado nunca é inserido automaticamente. O usuário precisa tocar em **Inserir**. Também é possível copiar o resultado.

## Configuração local

Crie `local.properties` na raiz do projeto, sem fazer commit:

```properties
AI_MODEL=gemini-2.5-flash
```

O projeto já possui `firebase-ai` no Firebase BoM. Para chamadas reais, o aplicativo precisa estar conectado a um projeto Firebase com Firebase AI Logic habilitado, App Check configurado e um `google-services.json` correspondente ao `applicationId`.

Não coloque chave da Gemini, token do App Check ou segredo em Kotlin, no manifesto ou no repositório. A SDK Firebase AI Logic deve intermediar a chamada.

## Privacidade

O agente não é executado em campos de senha nem quando o modo incógnito está ativo. O texto só é enviado quando o usuário escolhe uma ação. O limite de entrada é de 4.000 caracteres para evitar chamadas acidentais muito grandes.

## Estrutura

- `app/src/main/java/com/example/keyboard/ai/AiAssistant.kt`: modelo, prompt e ações permitidas.
- `app/src/main/java/com/example/keyboard/ai/AiAssistantPanel.kt`: painel visual e confirmação de inserção.
- `CustomInputMethodService.kt`: captura protegida do texto, chamada assíncrona e inserção no campo.
- `SuggestionBar.kt`: botão de acesso ao assistente.

## Próxima etapa

Os recursos exclusivos observados no APK, como o atalho de lanterna por movimento e os serviços de música, devem ser reconstruídos no código-fonte em módulos separados. Não é recomendável copiar bytecode do APK para dentro do projeto, pois isso dificulta testes, manutenção e futuras atualizações.
