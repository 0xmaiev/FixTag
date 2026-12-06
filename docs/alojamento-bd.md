# FixTag: alojamento da base de dados

Alternativas, de preferência gratuitas, para alojar a base de dados da versão de 06/12, e as vantagens e desvantagens das mais viáveis · Hugo Carvalho (a36295) · novembro de 2026

## 1. O que é preciso alojar

A base de dados do FixTag é PostgreSQL 17 e só a API, escrita em Rust (Axum e sqlx), a usa. A aplicação Android nunca se liga diretamente à base de dados: lê e escreve na sua base de dados local (Room) e sincroniza com a API em segundo plano, através do WorkManager. Alojar a base de dados é, por isso, ter um PostgreSQL a que a API chegue por uma ligação cifrada.

O código impõe estas condições à escolha:

- **PostgreSQL normal, sem extensões.** O esquema usa tipos enumerados, *triggers* em PL/pgSQL e `gen_random_uuid()`, que faz parte do PostgreSQL desde a versão 13. Qualquer serviço com PostgreSQL 13 ou mais recente serve sem alterações, porque muda só o `database_url` da configuração. As migrações correm sozinhas sempre que a API arranca.
- **Ligação cifrada.** O sqlx está compilado com `tls-rustls`, e os serviços geridos exigem TLS (`sslmode=require`).
- **Instruções preparadas.** O sqlx prepara cada consulta e guarda-a em cache (até 100 por ligação), em ligações que ficam abertas. Os *poolers* em modo transação (PgBouncer, Supavisor) podem não aceitar isso, por isso a ligação deve ser direta ou em modo sessão.
- **Pouco volume.** As tabelas guardam texto, datas e identificadores. Mesmo com dezenas de milhares de ocorrências, a base de dados fica na ordem das dezenas de MB. As fotos e os áudios não estão na base de dados: a API grava-os em disco e a base de dados guarda só a chave de cada ficheiro (`storage_key`).
- **Dados pessoais.** Com os cidadãos, a base de dados passa a ter nomes, emails e a localização de quem reporta. Deve ficar numa região da União Europeia, pelo RGPD, o que também reduz a latência a partir de Portugal.
- **Tolerância a esperas.** Como a app é offline-first, ninguém fica à espera do servidor: o envio é feito em segundo plano, com novas tentativas. Uma base de dados que adormece quando não é usada e demora alguns instantes a acordar é aceitável, o que alarga bastante as opções gratuitas.

## 2. Critérios

| Critério | Porquê |
|---|---|
| Custo zero, de preferência sem cartão de crédito | projeto académico, sem orçamento |
| PostgreSQL compatível, com TLS | o código não muda, só a configuração |
| Sem prazo de validade | tem de estar disponível até à avaliação |
| Região na União Europeia | dados pessoais dos cidadãos (RGPD) e latência |
| Cópias de segurança | recuperar de uma migração errada ou de um problema na demonstração |
| Pouca manutenção | o tempo vai para a app, não para administrar servidores |

<div class="keep" markdown="1">

## 3. Opções consideradas

Planos gratuitos tal como estavam publicados a 24/11/2026.

| Opção | Plano gratuito | Avaliação |
|---|---|---|
| **Neon**<br><small>PostgreSQL gerido, *serverless*</small> | 1 GB por projeto; 100 CU-hora de computação por mês e projeto (400 h a 0,25 CU); suspende ao fim de 5 min sem uso; sem cartão | **escolhida** |
| **Supabase**<br><small>PostgreSQL gerido, com armazenamento de ficheiros</small> | 500 MB de base de dados e 1 GB de ficheiros; 2 projetos ativos; pausa ao fim de 1 semana sem atividade | alternativa |
| **Alojamento próprio**<br><small>o `docker-compose.yml` do projeto numa máquina virtual gratuita ou num computador próprio</small> | limitado só pela máquina | plano B e desenvolvimento |
| Aiven<br><small>PostgreSQL gerido</small> | 1 CPU, 1 GB de RAM, 1 GB de disco, 20 ligações; desligado quando não é usado; sem cartão | viável, mas com menos margem |
| Azure for Students<br><small>PostgreSQL Flexible Server</small> | créditos sem cartão, com o email da universidade; o B1MS (750 h/mês, 32 GB) é gratuito durante 12 meses, a confirmar para a conta de estudante | viável, mais trabalhoso de configurar |
| Render<br><small>PostgreSQL gerido</small> | 1 GB, mas expira 30 dias depois de criado (é apagado 14 dias depois) e não tem cópias de segurança | excluída |
| AWS RDS, Google Cloud SQL<br><small>PostgreSQL gerido</small> | sem plano gratuito permanente: créditos iniciais e cartão obrigatório | excluídas |
| Firebase (Firestore)<br><small>base de dados NoSQL com SDK para Android</small> | gratuito, com limites diários | excluída: obrigava a reescrever a API e o modelo de dados |

</div>

## 4. As três opções mais viáveis

<div class="opt" markdown="1">

### 4.1 Neon (a escolhida)

Um PostgreSQL gerido em que a computação está separada do armazenamento. A instância suspende-se ao fim de 5 minutos sem pedidos e volta a arrancar com a ligação seguinte. O plano gratuito é permanente e não pede cartão.

<div class="pc" markdown="1">
<div class="pro" markdown="1">
#### Vantagens

- PostgreSQL normal: o código não muda, só o `database_url`.
- Região de Frankfurt (`aws-eu-central-1`), na União Europeia e perto de Portugal.
- 1 GB por projeto chega com muita folga para dados sem anexos.
- Ramos (*branches*): uma cópia da base de dados em segundos, por exemplo uma para a demonstração e outra para o desenvolvimento.
- Restauro para qualquer momento das últimas 6 horas, útil depois de uma migração errada.
- Nada para administrar: atualizações e segurança ficam com o fornecedor.
</div>
<div class="con" markdown="1">
#### Desvantagens

- A primeira ligação depois de uma pausa espera que a instância arranque. As ligações que o sqlx tinha abertas caem, mas o sqlx testa cada ligação antes de a usar e volta a ligar-se. O utilizador não nota, porque o envio é feito em segundo plano.
- 100 CU-hora por mês: se a base de dados nunca adormecesse (por exemplo, muitos telemóveis a sincronizar de 15 em 15 minutos, desfasados), gastaria cerca de 180 CU-hora a 0,25 CU e ficaria suspensa até ao mês seguinte. Com os poucos dispositivos de um projeto académico, fica longe disso, mas convém acompanhar o consumo no painel.
- Sem cópias de segurança agendadas no plano gratuito: fazer um `pg_dump` antes dos momentos importantes, como a entrega e a demonstração.
- As fotos não estão incluídas: ficam no disco da API ou, num alojamento sem disco, numa tabela da própria base de dados (secção 5), o que gasta parte do 1 GB.
</div>
</div>

</div>

<div class="opt" markdown="1">

### 4.2 Supabase

Uma plataforma construída sobre PostgreSQL, que junta à base de dados autenticação, uma API gerada automaticamente e armazenamento de ficheiros.

<div class="pc" markdown="1">
<div class="pro" markdown="1">
#### Vantagens

- PostgreSQL normal, com regiões na União Europeia (Frankfurt, por exemplo).
- 1 GB de armazenamento de ficheiros, com uma API compatível com S3: as fotos e os áudios podiam ir para lá, o que resolvia o disco da API.
- Painel web com editor de tabelas e de SQL, útil para mostrar e corrigir dados.
- Plano gratuito sem cartão de crédito.
</div>
<div class="con" markdown="1">
#### Desvantagens

- Os projetos gratuitos são pausados ao fim de uma semana sem atividade e têm de ser reativados no painel. Entre a entrega e a avaliação, a base de dados pode ficar parada.
- 500 MB de base de dados (chega, mas é metade do Neon) e sem cópias de segurança automáticas no plano gratuito.
- A ligação direta é só por IPv6. Por IPv4 é preciso usar o *pooler* (Supavisor) em modo sessão, na porta 5432, porque em modo transação (porta 6543) as instruções preparadas do sqlx falham.
- A autenticação, a API automática e o tempo real repetem o que a API em Rust já faz. Da plataforma, ficariam a ser usados só a base de dados e o armazenamento.
</div>
</div>

</div>

<div class="opt" markdown="1">

### 4.3 Alojamento próprio

O projeto já tem um `docker-compose.yml` com o PostgreSQL 17 que se usa no desenvolvimento. A mesma configuração pode correr, com a API ao lado, numa máquina virtual gratuita (por exemplo, nas instâncias Arm *Always Free* da Oracle Cloud) ou num computador próprio.

<div class="pc" markdown="1">
<div class="pro" markdown="1">
#### Vantagens

- Igual ao ambiente de desenvolvimento: as mesmas versões e a mesma configuração, sem surpresas.
- Sem limites de armazenamento, de ligações ou de computação além dos da máquina. Não adormece nem expira.
- A API, a base de dados e as fotos ficam juntas, e as fotos ficam em disco sem mudar código.
- Controlo total sobre a versão, as extensões, a configuração e as cópias de segurança.
</div>
<div class="con" markdown="1">
#### Desvantagens

- Tudo fica a cargo de quem a mantém: atualizações do sistema, firewall, TLS na API, cópias de segurança (um `pg_dump` agendado) e monitorização. O PostgreSQL não deve ficar exposto à Internet.
- Oracle Cloud: pede um cartão de crédito para verificar a identidade, a capacidade Arm nem sempre está disponível, e as instâncias com pouca utilização durante 7 dias podem ser recuperadas pela Oracle. Em 2026 foi noticiado que a quota gratuita Arm passou para metade, por isso as condições podem voltar a mudar.
- Computador próprio: só está disponível enquanto estiver ligado, e a ligação de casa pode não ter IP fixo nem aceitar ligações de fora, o que obriga a um túnel.
</div>
</div>

</div>

## 5. Escolha

- **Base de dados: Neon, na região de Frankfurt.** Custo zero, o mesmo PostgreSQL 17 do desenvolvimento e nada para administrar. O seu ponto fraco, adormecer quando não é usada, é absorvido pela arquitetura offline-first da app.
- **Fotos e áudios.** Hoje ficam no disco da API, e a base de dados guarda só a chave de cada ficheiro. Como a API lhes acede através de uma interface própria (`Storage`), mudar o sítio onde ficam não mexe no resto do código. Num alojamento sem disco permanente, a opção mais simples é guardá-los na própria base de dados, numa tabela à parte: não acrescenta nenhum serviço nem credenciais, e os ficheiros entram nas cópias de segurança da base de dados. Para isso, a app passa a reduzir as fotos antes de as enviar (cerca de 300 KB cada, em vez dos vários MB da câmara), e 1 GB chega para alguns milhares. Se o volume crescer, um serviço compatível com S3, como o armazenamento do Supabase, fica como alternativa. Se a API correr numa máquina própria, os ficheiros ficam em disco, como agora.
- **Plano B: o `docker-compose.yml` do repositório, numa máquina própria.** Como tudo é PostgreSQL normal, mudar de fornecedor é um `pg_dump` e um `pg_restore`, sem alterar código.
- **Antes da entrega e da apresentação:** um `pg_dump` da base de dados e, se for preciso repor os dados de exemplo, `cargo run -- seed`.

<div class="keep" markdown="1">

### E a API?

O alojamento da API não faz parte do que é pedido, mas a escolha da base de dados depende dele. A API compila para um único executável e corre em qualquer serviço que aceite um contentor Docker, de preferência na mesma região da base de dados. Há três pontos a ter em conta:

- **Serviço adormece.** No plano gratuito mais comum para isto (Render), o serviço adormece ao fim de 15 minutos sem pedidos e demora cerca de um minuto a acordar. A sincronização em segundo plano tolera essa espera.
- **Disco apagado.** No mesmo serviço, o disco é apagado sempre que o serviço reinicia, o que volta a obrigar a guardar as fotos fora dele.
- **Compilação.** A API compila sem acesso à base de dados: as consultas são verificadas pelos testes, não durante a compilação. As migrações ficam embutidas no executável e correm sempre que a API arranca, por isso a base de dados nova fica pronta no primeiro arranque.

</div>

## Fontes

<div class="fontes" markdown="1">
Consultadas a 24/11/2026.

- Neon: [preços](https://neon.com/pricing), [planos](https://neon.com/docs/introduction/plans), [regiões](https://neon.com/docs/introduction/regions)
- Supabase: [preços](https://supabase.com/pricing), [instruções preparadas e Supavisor](https://supabase.com/docs/guides/troubleshooting/disabling-prepared-statements-qL8lEL)
- Aiven: [PostgreSQL gratuito](https://aiven.io/free-postgresql-database)
- Render: [plano gratuito](https://render.com/docs/free)
- Microsoft: [PostgreSQL com a conta gratuita do Azure](https://learn.microsoft.com/azure/postgresql/flexible-server/how-to-deploy-on-azure-free-account), [Azure for Students](https://azure.microsoft.com/free/students/)
- Oracle: [recursos Always Free](https://docs.oracle.com/iaas/Content/FreeTier/resourceref.htm)
- sqlx 0.9: valores por omissão do *pool* (`test_before_acquire`) e da cache de instruções preparadas, no código-fonte da biblioteca

Documento redigido com o apoio de uma ferramenta de IA (Claude, da Anthropic), a partir do código do projeto e das páginas acima.
</div>
