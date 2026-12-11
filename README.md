# KickAndroid

## ⬇️ [Baixar o app (KickAndroid.apk)](https://github.com/eoqferraz/KickAndroid/raw/main/KickAndroid.apk)

**No Fire TV:** abra o app **Downloader**, digite o endereço abaixo e instale:

```
https://github.com/eoqferraz/KickAndroid/raw/main/KickAndroid.apk
```

---

Player leve de lives do [Kick](https://kick.com) para **Fire TV e Android TV**, feito para aparelhos
antigos onde o app oficial não instala, como o Fire TV Stick 4K de 2018 (Fire OS 6, Android 7.1).

> **Projeto não oficial.** Não tem nenhuma afiliação com a Kick Streaming Pty Ltd. Ele usa a API
> interna do site do Kick, que não é documentada: se o Kick mudar algo, o app pode parar de funcionar
> até ser ajustado.

## Recursos

- **Favoritos** na tela inicial, com status ao vivo, número de espectadores e título da live
- **Busca** de canais por nome (ao vivo primeiro), com opção de assistir ou favoritar
- **Player nativo** (Media3/ExoPlayer, HLS) com decodificação por hardware: usa cerca de 5% de CPU num Fire TV Stick 4K de 2018
- **Qualidade máxima** ajustável (Auto, 1080p, 720p, 480p, 360p), também durante a live
- **Troca de canal** entre favoritos com cima/baixo ou Canal +/−
- Se o canal estiver offline, o app confere de novo sozinho a cada minuto
- Sem anúncios, sem rastreamento, só a permissão de internet

Funciona a partir do Android 5.0 (API 21).

## Instalar

Baixe o [`KickAndroid.apk`](https://github.com/eoqferraz/KickAndroid/raw/main/KickAndroid.apk)
(sempre a versão mais recente) ou pegue uma versão específica em [Releases](../../releases).

- **No Fire TV, pelo Downloader:** digite `https://github.com/eoqferraz/KickAndroid/raw/main/KickAndroid.apk`
  e o Downloader baixa e abre o instalador. Se pedir, libere "Apps de fontes desconhecidas" para o
  Downloader em Configurações → Minha Fire TV → Opções do desenvolvedor.
- **Pelo PC, com ADB:**
  ```sh
  adb connect <ip-do-fire-tv>
  adb install -r KickAndroid.apk
  ```

O APK das releases é assinado com uma chave de desenvolvimento local.

## Controles

| Tela | Botão | Ação |
|---|---|---|
| Favoritos | OK | Abre a live |
| Favoritos | Segurar OK | Mover para cima/baixo, remover |
| Busca | OK num resultado | Assistir agora / adicionar ou remover dos favoritos |
| Player | Cima/baixo, Canal +/− | Favorito anterior/próximo |
| Player | OK | Mostra informações da live |
| Player | ☰ (menu) | Qualidade máxima |
| Player | Voltar | Volta para os favoritos |

## Compilar

Precisa do JDK 17 e do Android SDK (platform 34, build-tools 34).

```sh
# crie local.properties com: sdk.dir=<caminho do Android SDK>
./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
# saída: app/build/outputs/apk/release/app-release.apk
```

## Como funciona

- `KickApi.java`: `GET https://kick.com/api/v2/channels/<canal>` devolve o status e o `playback_url`
  (HLS do Amazon IVS, com um token que expira, então o app pede um link novo a cada vez que abre);
  `GET https://kick.com/api/search?searched_word=<texto>` faz a busca.
- `PlayerActivity.java`: toca o HLS com o ExoPlayer, limitando a resolução pela qualidade escolhida.
- `MainActivity.java` / `SearchActivity.java`: telas feitas para navegar com o controle remoto.
