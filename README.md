# Stride

**Every stride counts. Cada passada conta.**

Stride é um app Android de código aberto para gravar caminhadas, corridas, pedais e trilhas com GPS. Mostra distância, ritmo, altitude e estatísticas da sua evolução, com metas, recordes, sequências e conquistas calculados no próprio celular. Não tem anúncios, não pede conta e não usa nuvem: todos os seus dados ficam no seu celular.

> 🚧 **Versão de testes (0.1).** A identidade visual é a "Pulso": coral, lima e tinta, Barlow Condensed e o símbolo S inclinado a 16°.

## Baixar

O APK de testes é gerado automaticamente a cada atualização e fica na pré-release **[dev](../../releases/tag/dev)**. Ele ainda não é uma versão estável.

O pacote do app é `app.stride`.

## Compilar

O build roda no GitHub Actions (`.github/workflows/build.yml`) a cada push. Para compilar na sua máquina, use JDK 21:

```bash
./gradlew assembleDebug
```

## Privacidade

A política de privacidade está em [doc/privacy-policy.md](doc/privacy-policy.md).

## Licença

Stride é software livre, distribuído sob a **GNU General Public License v3.0 ou posterior**. É derivado do código aberto de Jannis Scheibe e colaboradores, também GPL-3.0; os avisos de copyright originais foram mantidos nos arquivos de código. Veja [LICENSE.txt](LICENSE.txt) e os avisos de terceiros em [NOTICE.md](NOTICE.md).

- Fontes Barlow e Barlow Condensed, de Jeremy Tribby: SIL Open Font License 1.1
- Ícones [Phosphor](https://phosphoricons.com), de Helena Zhang e Tobias Fried: licença MIT (sinal de GPS e Bluetooth)
- Ícones da interface e dos tipos de atividade adaptados do [Font Awesome Free](https://fontawesome.com), da Fonticons, Inc.: CC BY 4.0, e do [Tabler Icons](https://tabler.io/icons): MIT (alterados: os de atividade inclinados 10°; nos de movimento, rastros de velocidade)
- Mapas © colaboradores do OpenStreetMap

---

## English

**Stride** is an open-source Android app for recording walks, runs, rides and hikes with GPS, with goals, records, streaks and achievements computed on the device. No ads, no account, no cloud. Licensed under GPL-3.0-or-later; derived from open source code by Jannis Scheibe and contributors.
