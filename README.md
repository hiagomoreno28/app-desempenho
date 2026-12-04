# Hábitos

App Android de hábitos, feito sob medida para uso pessoal. Lista os hábitos do dia, marca como feito com um toque e mostra a sequência (streak) de cada um. Os dados ficam só no celular: sem conta, sem servidor e sem internet.

## Como instalar no celular

1. No celular, abra **github.com/hiagomoreno28/app-desempenho/releases/download/ultima/habitos.apk**
   (ou a página **Releases** do repositório, release **ultima**). Também dá para pegar em **Actions → Gerar APK → último build → Artifacts**.
2. Toque no arquivo baixado. Na primeira vez o Android pede para permitir instalar apps desta fonte: permita.
3. Para atualizar, baixe o APK novo e instale por cima. Os dados continuam lá.

Cada push na branch `main` gera um APK novo e substitui a release `ultima`. Pull requests também compilam o APK (fica em Artifacts), mas não publicam a release.

## Funções

- **Hoje:** lista dos hábitos com o progresso do dia ("3 de 5 feitos"). Toque no círculo para marcar como feito. Embaixo de cada hábito aparecem os últimos 7 dias, e dá para marcar um dia que você esqueceu.
- **Sequência:** dias seguidos feitos. Se hoje ainda não foi marcado, a sequência conta até ontem e só zera se o dia passar em branco.
- **Detalhe do hábito:** sequência atual, melhor sequência, % dos últimos 30 dias, total de dias feitos e um calendário das últimas 15 semanas (toque num dia para marcar ou desmarcar). Também edita nome, ícone e cor, ou exclui o hábito.
- **Backup:** ícone de salvar no topo da tela Hoje. Exporta tudo para um arquivo `.json` (escolha onde salvar, por exemplo no Google Drive) e restaura a partir dele. Restaurar substitui todos os dados do app.

### Formato do backup

```json
{
  "app": "habitos",
  "version": 1,
  "exportedAt": "2026-12-04",
  "habits": [
    {
      "name": "Ler",
      "icon": "📚",
      "color": "#FF4EA8FF",
      "createdAt": "2026-11-01",
      "position": 0,
      "archived": false,
      "done": ["2026-11-01", "2026-11-02"]
    }
  ]
}
```

## Como o APK é gerado

Não precisa de Android Studio nem de conta em nenhum serviço. Quem compila é o GitHub Actions (`.github/workflows/build.yml`):

1. A cada push na `main` (ou manualmente em **Actions → Gerar APK → Run workflow**), o workflow instala o JDK 17 e o Android SDK.
2. Roda os testes (`./gradlew testReleaseUnitTest`) e depois `./gradlew assembleRelease`.
3. Apaga a release `ultima` antiga e cria outra com o `habitos.apk` anexado. Por isso o link de download nunca muda.

A chave de assinatura `app/habitos.keystore` fica no repositório de propósito: todo APK sai com a mesma assinatura, então cada versão nova instala por cima da anterior sem perder dados. Serve só para uso pessoal; para publicar na Play Store seria preciso uma chave privada guardada em GitHub Secrets.

### Compilar no próprio PC (opcional)

Se um dia tiver o Android SDK instalado (Android Studio ou command-line tools, com `ANDROID_HOME` configurado) e o JDK 17:

```
./gradlew assembleRelease
```

O APK sai em `app/build/outputs/apk/release/app-release.apk`. No Windows use `gradlew.bat assembleRelease`.

## Para mexer no código

Kotlin + Jetpack Compose + Room, Android 8.0 (API 26) ou mais novo.

- `data/` – banco (tabelas `habits` e `checks`), cálculo de sequência (`Streaks.kt`) e backup JSON (`Backup.kt`)
- `MainViewModel.kt` – estado das telas, marcar/desmarcar, criar/editar/excluir, exportar/importar
- `ui/` – telas: `HomeScreen` (Hoje), `HabitDetailScreen`, `HabitEditorDialog`, `BackupScreen`
- `app/src/test/` – testes de sequência e do backup
