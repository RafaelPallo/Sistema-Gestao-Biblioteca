# Sistema de Biblioteca

Aplicação desktop em Java (Swing + SQLite) para controlar acervo, empréstimos, devoluções e reservas.

## Como rodar

- **IntelliJ:** abra a pasta como projeto Maven e execute a classe `br.com.biblioteca.view.BibliotecaApp` (método `main`).
- **Banco de dados:** o arquivo `biblioteca.db` e a pasta `capas/` ficam na pasta de onde o programa é executado
  (no IntelliJ, a raiz do projeto). Na primeira abertura o banco antigo é atualizado automaticamente, sem perder dados.
  **Faça uma cópia do `biblioteca.db` antes de abrir com esta versão.**
- **Testes:** `mvn test` (usam um banco temporário, nunca o seu `biblioteca.db`).

## Atalhos

`Ctrl+1` a `Ctrl+4` trocam de tela. `F5` recarrega os dados. O tema claro ou escuro fica no rodapé do menu e é lembrado.

## Regras de negócio

- Prazo do empréstimo: o menor entre o do leitor e o da obra (livro 7 dias, periódico 3 dias).
- Cada leitor tem um limite de empréstimos simultâneos (editável no cadastro).
- Leitor com devolução atrasada não pega outro livro até devolver.
- Multa por dia de atraso, calculada na devolução.
- Reservas só para obras sem cópia disponível. Quando uma cópia é devolvida (ou uma cópia nova é cadastrada), ela é
  separada para o primeiro da fila e só pode ser emprestada a essa pessoa.
- Obras, cópias e pessoas com histórico não podem ser excluídas; pessoas podem ser inativadas.
- O status Emprestada/Reservada de uma cópia é controlado pelo sistema; manualmente só se alterna Disponível e Danificada.
