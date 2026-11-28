# Passada

**Cada passada conta.**

Passada é um app Android de código aberto para gravar caminhadas, corridas, pedais e trilhas com GPS. Mostra distância, ritmo, altitude e estatísticas da sua evolução. Não tem anúncios, não pede conta e não usa nuvem: todos os seus dados ficam no seu celular.

> 🚧 **Versão de testes (0.1).** As quatro fases do redesenho já estão no código. Veja a [proposta de identidade e interface (PDF)](doc/proposta/Passada-proposta.pdf).

## Baixar

O APK de testes é gerado automaticamente a cada atualização e fica na pré-release **[dev](../../releases/tag/dev)**. Ele ainda não é uma versão estável.

O Passada usa o pacote `app.passada`, então pode ser instalado ao lado do FitoTrack sem substituí-lo.

## Baseado no FitoTrack

A política de privacidade está em [doc/privacy-policy.md](doc/privacy-policy.md).

O Passada é um fork do **[FitoTrack](https://codeberg.org/jannis/FitoTrack)**, criado por Jannis Scheibe e colaboradores. Toda a base de gravação, estatísticas, importação e exportação de GPX e backup vem do trabalho deles. Obrigado!

O README original do FitoTrack está em [doc/README-FitoTrack.md](doc/README-FitoTrack.md).

## Roteiro

| Fase | O que muda | Situação |
|---|---|---|
| 1. Base | Nome, pacote, ícone, cores, fontes Barlow e ícones Phosphor | ✅ |
| 2. Fluxo principal | Início, barra inferior, folha Nova atividade, gravação e notificação | ✅ |
| 3. Dados | Detalhe da atividade, estatísticas e gráficos | ✅ |
| 4. Publicação | Perfil e ajustes, Sobre, privacidade e textos para lojas | ✅ |

Próximos passos: estilo próprio do mapa, miniatura da rota nos cartões, capturas de tela novas e publicação no F-Droid.

## Compilar

O build roda no GitHub Actions (`.github/workflows/build.yml`) a cada push. Para compilar na sua máquina, use JDK 21:

```bash
./gradlew assembleDebug
```

## Licença

Passada é software livre, distribuído sob a **GNU General Public License v3.0 ou posterior**, a mesma licença do FitoTrack. Veja [LICENSE.txt](LICENSE.txt) e os avisos de terceiros em [NOTICE.md](NOTICE.md).

- Fontes Barlow e Barlow Condensed, de Jeremy Tribby: SIL Open Font License 1.1
- Ícones [Phosphor](https://phosphoricons.com), de Helena Zhang e Tobias Fried: licença MIT
- Ícones de tipo de atividade adaptados do [Font Awesome Free](https://fontawesome.com), da Fonticons, Inc.: CC BY 4.0 (alterados: inclinados 10° e com rastros de velocidade)
- Mapas © colaboradores do OpenStreetMap

---

## English

**Passada** is an open-source Android app for recording walks, runs, rides and hikes with GPS. No ads, no account, no cloud. It is a fork of [FitoTrack](https://codeberg.org/jannis/FitoTrack) by Jannis Scheibe and contributors, currently being redesigned with a new brand and interface. Licensed under GPL-3.0-or-later.
