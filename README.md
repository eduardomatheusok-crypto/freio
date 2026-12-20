# Freio

App Android pessoal para frear o uso automático do celular (brainrot).

## O que ele faz

- **Pausa antes de abrir** Instagram, TikTok, Kwai etc.: respiração de alguns segundos + "por que você está abrindo?". Você escolhe entre **Deixa pra lá** ou **Abrir mesmo assim**.
- **Limite por sessão**: depois de X minutos seguidos, o app fecha e fica bloqueado por um tempo.
- **Tela preto e branco** na metade da sessão (opcional, precisa de ADB uma vez).
- **Bloqueia Reels e Shorts**, mesmo se o Instagram/YouTube não estiverem na lista de pausa.
- **Estatísticas**: vezes que pegou o celular, tentativas, desistências, maior sessão contínua e motivo mais comum.
- **Pausar a proteção dá trabalho**: você digita uma frase, espera 10 min e só então pausa por 30 min.
- **Modo blindado** (opcional): bloqueia as telas do sistema que desligam ou desinstalam o Freio e trava as regras.

Tudo fica só no celular. Não tem internet, conta nem servidor.

## Como gerar o APK (sem Android Studio)

1. Suba este projeto num repositório do GitHub (branch `main`).
2. A aba **Actions** compila sozinha, em uns 3 a 5 minutos.
3. Abra a aba **Releases** do repositório pelo celular e baixe o **Freio.apk**.

Cada push novo gera um APK novo, que instala por cima do anterior sem perder os dados.
Para rodar de novo sem mudar nada: **Actions → Build APK → Run workflow**.

## Instalar e ativar

1. Abra o `Freio.apk` e permita "instalar apps desconhecidos" para o navegador ou gerenciador de arquivos.
2. Abra o Freio e toque em **Abrir Acessibilidade** → Freio → ativar.
3. **Android 13+**: se aparecer "configuração restrita", vá em **Configurações → Apps → Freio → ⋮ → Permitir configurações restritas**, volte e ative.
4. Samsung/Xiaomi: tire o Freio da otimização de bateria (Configurações → Apps → Freio → Bateria → Sem restrições), senão o sistema pode matar o serviço.

## Escala de cinza automática (opcional)

Com o celular ligado num PC com ADB (depuração USB ativa):

```
adb shell pm grant com.eduardo.freio android.permission.WRITE_SECURE_SETTINGS
```

Só precisa fazer uma vez.

## Se o bloqueio de Reels/Shorts parar de funcionar

Instagram e YouTube mudam os IDs das telas em atualizações. Para descobrir os novos:

```
adb shell uiautomator dump /sdcard/tela.xml && adb pull /sdcard/tela.xml
```

Rode isso com o Reels aberto, procure `resource-id` com `clips` (Instagram) ou `reel` (YouTube) e adicione em `Apps.kt` → `SHORT_FORM_IDS`.

## Modo blindado: cuidado

Ele bloqueia qualquer tela de Configurações que mostre o nome "Freio", incluindo a lista de Acessibilidade.
Para mexer, pause pelo app (frase + 10 min). Se der algum problema, reiniciar em **modo de segurança** desativa apps de terceiros.

## Estrutura

| Arquivo | Função |
|---|---|
| `FreioService.kt` | Serviço de acessibilidade: detecta app aberto, sessão, Reels/Shorts, modo blindado |
| `Overlay.kt` | Telas de pausa e de bloqueio desenhadas por cima de tudo |
| `MainActivity.kt` | Estatísticas, regras e fluxo de pausa |
| `Db.kt` | SQLite com eventos e sessões |
| `Prefs.kt` | Configurações |
| `Apps.kt` | Lista de apps e IDs de Reels/Shorts |
| `Grayscale.kt` | Liga/desliga a monocromia |
