# TAFF Operacional — Versão Exclusiva para Google Planilhas

Esta pasta contém a versão 100% autônoma do **TAFF Operacional** feita para rodar diretamente dentro de uma **Planilha Google** usando **Google Apps Script**, salvando tudo nas próprias abas da planilha (`Divisoes`, `Instrutores`, `Questoes`, `Avaliacoes`, `Efetivos` e `Configuracoes`).

## Como instalar na sua Planilha Google (2 minutos)

1. Crie ou abra uma planilha em [sheets.google.com](https://sheets.google.com).
2. No menu superior, clique em **Extensões → Apps Script**.
3. No arquivo `Código.gs` (ou `Code.gs`) padrão, apague todo o conteúdo e cole o código completo de `google-sheets/Codigo.gs`.
4. Clique no botão **+** ao lado de *Arquivos* → **HTML**, dê o nome exato **`Index`** (o editor salvará como `Index.html`) e cole todo o conteúdo de `google-sheets/Index.html`.
5. Clique no ícone de **Salvar projeto** (`Ctrl+S`).
6. Volte para a aba da sua Planilha Google e **recarregue a página** (`F5`).
7. Aparecerá o menu **TAFF OPERACIONAL** no topo da planilha:
   - Clique em **TAFF OPERACIONAL → Inicializar Abas e Dados Padrão** (na 1ª vez, aceite as permissões da sua conta Google para o script gerenciar a planilha).
   - Clique em **TAFF OPERACIONAL → Abrir Terminal TAFF** (ou **Abrir Painel Lateral**) para usar o sistema completo.

## Opcional: Abrir por Link Web da própria Planilha
No editor do Apps Script, você também pode clicar em **Implantar → Nova implantação → App da Web** para gerar um link direto onde toda a equipe autorizada abre o terminal no navegador gravando direto na mesma planilha.
