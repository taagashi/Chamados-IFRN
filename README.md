# Chamados IFRN

API para gerenciamento de chamados de suporte do IFRN, desenvolvida com Java 21, Spring Boot e PostgreSQL. Permite abrir e acompanhar chamados, atribuir atendimentos a técnicos, registrar soluções e gerenciar setores e categorias, com autenticação JWT e permissões para solicitantes, técnicos e administradores.

## Como rodar com Docker

É necessário ter Docker e Docker Compose instalados. O build da aplicação é feito dentro do container, sem precisar instalar Java ou Maven na máquina.

Na raiz do projeto, crie ou ajuste o arquivo `.env` com as configurações de desenvolvimento:

```env
DATASOURCE_NAME=ifrn_database
DATASOURCE_USERNAME=ifrn
DATASOURCE_PASSWORD=admin
DATASOURCE_URL=jdbc:postgresql://ifrn_datasource:5432/ifrn_database
```

O endereço do banco usa `ifrn_datasource`, nome do serviço no Docker Compose.

Suba a aplicação e o banco:

```bash
docker compose up -d --build
```

As tabelas são criadas automaticamente pelo Flyway. Após a inicialização, acesse:

- API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui/index.html
- Verificação do servidor: http://localhost:8080/server

Para acompanhar os logs:

```bash
docker compose logs -f ifrn_chamados
```

Para parar os serviços:

```bash
docker compose down
```

Os dados do PostgreSQL são preservados em um volume Docker. As portas 8080 e 5432 precisam estar disponíveis.
