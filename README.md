# ciênc.io para Android

Versão Android do **ciênc.io**: curiosidades científicas em português, a foto astronômica do dia da NASA, imagens da natureza e um espaço para guardar suas próprias descobertas.

O app iOS fica em `ciencio-ios`, e o site em `ciencio-web`. Os três usam o mesmo visual (tema escuro com o verde `#1BD96A`) e o mesmo catálogo de curiosidades.

## Abas

- **Descobrir**: foto do dia da NASA (traduzida no aparelho), filtros por área e curiosidades com imagem.
- **Fotos**: imagens da NASA Image Library e do iNaturalist. Puxe para atualizar.
- **Minhas**: curiosidades e fotos criadas pelo usuário, salvas só no aparelho. Segure um item para apagar.
- **Ajustes** (engrenagem na aba Minhas): tradução automática, área favorita, espaço ocupado, limpar cache de imagens, apagar todo o conteúdo, suporte, privacidade e créditos.

## Baixar

A versão mais recente fica em [Releases](https://github.com/dmrangel/ciencio-android/releases). Baixe o arquivo `.apk` no celular, abra e permita "instalar apps desconhecidos" quando o Android pedir. Requer Android 8.0 ou mais novo.

## Tecnologias

| Parte | Biblioteca |
|---|---|
| Interface | Jetpack Compose + Material 3 |
| Navegação | Navigation Compose |
| Banco local | Room (fotos salvas como arquivos em `files/fotos`) |
| Rede | OkHttp + kotlinx.serialization |
| Imagens | Coil 3 (com cache em memória e disco) |
| Tradução | ML Kit Translation, no próprio aparelho |

Mínimo: Android 8.0 (API 26). Identificador: `io.github.dmrangel.ciencio`.

## Rodar

1. Abra a pasta no Android Studio e espere o Gradle sincronizar.
2. Rode no emulador ou num celular com a depuração USB ativada.

### Chave da NASA (opcional)

Sem configuração, o app usa a `DEMO_KEY` da NASA, limitada a uns 10 pedidos por hora.
Peça uma chave grátis em https://api.nasa.gov e coloque no arquivo `local.properties` (que não vai para o git):

```properties
NASA_API_KEY=SUA_CHAVE_AQUI
```

O build expõe a chave em `BuildConfig.NASA_API_KEY`. Nunca commite a chave: ela vai dentro do app publicado e pode ser extraída, então use só chaves grátis.

## Testes

```bash
./gradlew testDebugUnitTest
```

Testes de unidade: catálogo, curiosidade do dia, APOD (datas de Nova York, resposta quebrada, vídeo, crédito), redução de fotos, texto da confirmação de apagar e cálculo de espaço.

Os testes de interface (`app/src/androidTest`) precisam de um emulador ou aparelho conectado:

```bash
./gradlew connectedDebugAndroidTest
```

## Conteúdo

As curiosidades ficam em `app/src/main/assets/curiosidades.json`. Cada uma pode apontar para uma imagem:

```json
"imagem": { "fonte": "inaturalist", "termo": "Octopus vulgaris" }
```

`fonte` pode ser `inaturalist` (nome científico), `nasa` (termo de busca) ou `wikipedia` (título do artigo em português).

## Publicar uma versão

1. Aumente `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Com a chave de assinatura configurada em `keystore.properties` (fora do git), rode `./gradlew assembleRelease`.
3. Crie a release no GitHub com o APK de `app/build/outputs/apk/release/`.

Toda versão precisa ser assinada com a **mesma chave**; sem ela, o Android não instala a atualização por cima da versão anterior.

## Licença

Código sob a licença MIT (veja `LICENSE`).

## Licenças de terceiros

- Fonte Space Grotesk: SIL Open Font License 1.1 (`app/src/main/assets/SpaceGrotesk-OFL.txt`).
- Imagens exibidas no app vêm da NASA, do iNaturalist e do Wikimedia Commons, sempre com crédito ao autor.
