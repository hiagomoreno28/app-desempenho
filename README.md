# Desempenho

App Android pessoal de hábitos, métricas da vida, finanças e progresso. Tudo fica no celular: sem conta, sem servidor e sem internet.

## Como instalar no celular

1. No celular, abra **github.com/hiagomoreno28/app-desempenho/releases/download/ultima/desempenho.apk**
   (ou a página **Releases** do repositório, release **ultima**). Também dá para pegar em **Actions → Gerar APK → último build → Artifacts**.
2. Toque no arquivo baixado e permita instalar apps desta fonte, se o Android pedir.
3. Para atualizar, baixe o APK novo e instale por cima. Os dados continuam lá.

O Desempenho usa o pacote `com.hiago.desempenho`, diferente do app "Hábitos" antigo (`com.hiago.habitos`). Ele instala como um app novo; o antigo pode ser desinstalado depois de exportar o backup dele.

## Como o APK é gerado

Quem compila é o GitHub Actions (`.github/workflows/build.yml`). Cada push na `main` roda os testes, gera o APK e substitui a release `ultima`, então o link de download nunca muda. Pull requests também compilam (o APK fica em Artifacts), mas não publicam a release.

A chave de assinatura `app/forja.keystore` fica no repositório de propósito e é a mesma do app Forja (repo `gym-stats`). Com a mesma chave, cada versão nova instala por cima da anterior, e o Desempenho pode ler os dados do Forja por uma permissão de assinatura. Serve só para uso pessoal, não para a Play Store.

## Estrutura do código

Kotlin + Jetpack Compose + Material 3 + Room, Android 8.0 (API 26) ou mais novo.

- `ui/theme/` – sistema visual: cores fixas (claro e escuro), as 8 cores de área, tipografia e espaçamentos
- `ui/components/` – componentes reutilizáveis: `ItemRow`, `CheckCircle`, `Stepper`, `RatingDots`, `ValueChip`, `ProgressRing`, `WeekStrip`, `Heatmap`, `Sparkline`, `MetricChart`, `StatTile`, `PeriodSelector`, `InsightCard`, `EmptyState`, desfazer
- `ui/AppNav.kt` – barra inferior com as 5 abas (Hoje, Áreas, Dinheiro, Mente, Progresso)
- `ui/reading/` – Leitura (dentro da aba Mente): estante, cronômetro com modo foco, metas, aprendizados e conquistas; a lógica fica em `data/Reading.kt`. Ao adicionar um livro dá para escanear a lombada com a câmera (`SpineScan.kt`): o texto é lido no celular pelo ML Kit e `data/SpineText.kt` monta a busca com título e autor
- `ui/body/` – Corpo (aberto pelo cartão em Hoje): água, sono, jejum com cronômetro e fotos de progresso guardadas só no celular; a lógica fica em `data/Body.kt` e os lembretes (notificações locais) em `Reminders.kt`
- `ui/CatalogScreen.kt` – catálogo interno com todos os componentes nos dois temas (Ajustes › Catálogo de componentes)
- `data/` – banco, cálculo de sequência e backup (.zip com JSON e, se ligado, fotos)
- `app/src/test/` – testes de unidade

O plano de construção tem 12 etapas, uma por pull request.
