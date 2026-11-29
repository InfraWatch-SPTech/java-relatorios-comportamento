# Relatórios InfraWatch

Gera relatórios PDF e CSV por servidor, com os últimos 7 dias de dados disponíveis na Gold, e envia ao S3.

## Configuração
Criar `.env` na raiz, usando `.env.example` como modelo. Preencher MySQL, AWS, bucket e horário diário:

RELATORIO_HORARIO=08:00

Horário de São Paulo. Não versionar o `.env`.

## Compilar
mvn clean package

## Gerar imediatamente e encerrar
java -jar target/relatorio-infrawatch.jar --agora

## Executar com agendamento diário
java -jar target/relatorio-infrawatch.jar

Manter o processo ativo. Para mudar o horário, editar o `.env` e reiniciar o programa.

## Arquivos no S3
relatorios/NOME_EMPRESA/ID_EQUIPAMENTO/relatorio_comportamento_AAAA-MM-DD.pdf
relatorios/NOME_EMPRESA/ID_EQUIPAMENTO/relatorio_comportamento_AAAA-MM-DD.csv

A data no nome corresponde à geração. Executar novamente no mesmo dia substitui os arquivos daquele dia.

## Requisitos
- Java 21 e Maven para compilar; Java 21 para executar.
- Acesso ao MySQL e ao S3.
- Credenciais AWS válidas ou role configurada no ambiente.
