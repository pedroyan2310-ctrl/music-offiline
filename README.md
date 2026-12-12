# Minhas Músicas — Player Offline

App Android simples que toca as músicas já baixadas/salvas no celular, sem precisar de internet. Toca em segundo plano, com notificação com play/pause, próxima e anterior.

## Como gerar o APK pelo GitHub (sem precisar instalar Android Studio)

1. Crie um repositório novo no GitHub (pode ser privado).
2. Envie todos os arquivos desta pasta para o repositório (pelo site do GitHub mesmo, arrastando os arquivos, ou com `git push`).
3. Assim que o código chegar na branch `main`, o GitHub já começa a compilar sozinho — tem um workflow em `.github/workflows/build-apk.yml` configurado pra isso.
4. Vá na aba **Actions** do repositório, abra a execução mais recente ("Build APK") e espere terminar (uns 3–5 minutos).
5. Quando terminar, desça até **Artifacts** e baixe o `app-debug-apk.zip`. Dentro dele está o `app-debug.apk`.
6. Transfira o APK pro celular (por e-mail, Google Drive, cabo USB, etc.) e abra o arquivo pra instalar. O Android vai pedir pra liberar "instalar de fontes desconhecidas" — é só permitir.

Se preferir, também dá pra criar uma *Release* automaticamente: basta criar uma tag `v1.0.0` (`git tag v1.0.0 && git push --tags`) e o APK é anexado direto na página de Releases.

## O que o app faz

- Lista todas as músicas já salvas no aparelho (usa o MediaStore do Android, então pega qualquer música baixada, de qualquer pasta/app).
- Tocar, pausar, próxima, anterior, aleatório e repetir.
- Continua tocando com a tela bloqueada ou com o app minimizado, com notificação e controles.
- 100% offline — não acessa internet nem precisa de conta.

## Estrutura do projeto

- `app/src/main/java/com/pedroyan/musicplayer/` — código Kotlin (MainActivity, serviço de reprodução, adapter da lista, leitura do MediaStore).
- `app/src/main/res/` — telas (layout), cores, textos e ícones.
- `.github/workflows/build-apk.yml` — workflow que builda o APK automaticamente no GitHub.

## Rodando localmente (opcional, se um dia instalar o Android Studio)

Abra a pasta no Android Studio e clique em Run — ou pelo terminal:

```
./gradlew assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.
