-- Prepara o MySQL para o projeto. Rode UMA vez, logado como root:
--   mysql -u root -p < mysql-setup.sql
-- (ou cole no MySQL Workbench / DBeaver e execute)
--
-- TROQUE a senha abaixo, e use a mesma no banco.properties.

-- Banco de verdade e banco só para testes (os testes APAGAM a tabela dele)
CREATE DATABASE IF NOT EXISTS loja       CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS loja_teste CHARACTER SET utf8mb4;

-- Um usuário só para o projeto (não use o root no código!)
CREATE USER IF NOT EXISTS 'nome'@'localhost' IDENTIFIED BY 'troque_essa_senha';

-- Ele só pode mexer nesses dois bancos
GRANT ALL PRIVILEGES ON loja.*       TO 'nome'@'localhost';
GRANT ALL PRIVILEGES ON loja_teste.* TO 'nome'@'localhost';
FLUSH PRIVILEGES;

-- A tabela "produto" NÃO precisa ser criada aqui:
-- o ProdutoDAOJdbc cria sozinho na primeira vez que o programa roda.
