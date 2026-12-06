<section class="cover">
<div class="uni"><strong>Universidade da Beira Interior</strong>Faculdade de Engenharia · Departamento de Informática</div>
<div class="middle">
<div class="kicker">Relatório do mini-projeto coletivo</div>
<h1>FixTag</h1>
<div class="tagline">Avarias em máquinas e problemas no espaço público, do registo à resolução</div>
<div class="rule"></div>
<div class="brief">Aplicação Android offline-first, com API própria · Programação de Dispositivos Móveis</div>
</div>
<dl>
<dt>Grupo</dt><dd>Hugo Carvalho, a36295 (trabalho individual)</dd>
<dt>Docente</dt><dd>Professor Paulo Fazendeiro</dd>
<dt>Data</dt><dd>6 de dezembro de 2026</dd>
<dt>Código</dt><dd>github.com/0xmaiev/FixTag, branch <code>entrega-12-06</code></dd>
</dl>
</section>

## Identificação e resumo

| Identificação | |
|---|---|
| Aplicação | FixTag |
| Grupo | Hugo Carvalho (a36295). O mini-projeto coletivo foi feito individualmente. |
| Repositório | <https://github.com/0xmaiev/FixTag> |
| Versão entregue | branch `entrega-12-06`; os APK das variantes `demo` e `full` estão na pasta `apk/` |
| Entregas anteriores | `entrega-10-27` (protocolo experimental) e `entrega-11-08` (trabalho prático) |

O FixTag regista avarias e acompanha-as até estarem resolvidas. Começou nas máquinas industriais de locais com pouca rede, como as pedreiras: o operador do cliente reporta a avaria no local, com descrição, gravidade, fotos, áudio e localização, mesmo sem ligação, e a assistência do fabricante atribui-a a um técnico e acompanha-a até ao fim.

Nesta versão, o âmbito alarga-se ao espaço público. Qualquer pessoa cria uma conta de cidadão e reporta problemas como um candeeiro apagado ou um passeio partido. O problema segue para a entidade pública, por exemplo um município, cuja área contém o local, e a assistência dessa entidade faz a triagem, dando-lhe uma gravidade, e atribui-o a um técnico. Os outros cidadãos podem dizer «também me afeta», em vez de reportarem o mesmo problema outra vez. Um mapa, comum a todos os perfis, mostra as ocorrências que cada perfil pode ver.

A solução é uma aplicação Android em Kotlin (Fragments, MVVM, Room, WorkManager, Retrofit e MapLibre), com duas variantes: a `demo`, que funciona só com dados locais e 19 perfis de exemplo, e a `full`, que sincroniza com uma API REST em Rust e PostgreSQL. Das funcionalidades planeadas para esta versão, ficaram por fazer a verificação de problemas já reportados antes de criar um novo, a pesquisa de moradas no mapa e a localização no formulário de máquinas (secção 2). As duas variantes compilam, os 11 testes unitários da aplicação passam em cada uma e os 26 testes do servidor também (secção 6).

[TOC]

## 1. Introdução e objetivos

### 1.1 Contexto e motivação

Quando uma máquina pesada pára numa pedreira, o operador costuma ligar ou mandar mensagens soltas à assistência, por WhatsApp ou e-mail, sem número de série, sem fotos organizadas e sem contexto. O fabricante perde tempo a perceber de que máquina se trata e qual é o problema, e não fica nenhum histórico por equipamento. Além disso, as pedreiras têm muitas vezes pouca ou nenhuma rede.

O espaço público tem o mesmo problema, com outras pessoas. Um cidadão que vê um candeeiro apagado ou um passeio levantado não sabe a quem o dizer, nem se alguém já o disse, e raramente sabe se ficou resolvido. Do lado do município, os pedidos chegam por canais diferentes, repetidos e sem localização exata.

### 1.2 Problema e público-alvo

O problema comum é levar um pedido de reparação, com o contexto certo, de quem o vê a quem o resolve, e deixar as duas partes acompanharem o estado. O FixTag tem três públicos:

- **Clientes industriais** (operadores e gestores), que reportam avarias nas suas máquinas.
- **Fabricantes e entidades públicas**, cuja assistência faz a triagem e atribui técnicos, e cujos técnicos resolvem.
- **Cidadãos**, sem organização, que reportam problemas no espaço público e acompanham os seus pedidos.

### 1.3 Objetivos

**Objetivo geral:** uma aplicação Android que registe pedidos de reparação no local, mesmo sem rede, e os acompanhe até estarem resolvidos, com o que cada perfil pode ver e fazer controlado no servidor.

**Objetivos específicos desta versão:**

1. Abrir a aplicação a cidadãos, com registo próprio, sem organização.
2. Acrescentar o tipo de organização *entidade pública*, com uma área geográfica, e encaminhar cada problema reportado para a entidade dessa área.
3. Permitir à assistência fazer a triagem dos problemas reportados, dando-lhes uma gravidade, e registá-la no histórico.
4. Juntar os cidadãos afetados pelo mesmo problema, com «também me afeta».
5. Mostrar as ocorrências num mapa, filtrado por perfil e por estado, e que continue a mostrar os marcadores sem rede.
6. Manter tudo o que já existia: funcionamento offline, sincronização e as regras de visibilidade de cada perfil.

### 1.4 Solução proposta

A aplicação continua *offline-first*: lê e escreve sempre na base de dados local (Room), e a sincronização com a API corre em segundo plano, através do WorkManager. A API, escrita em Rust (Axum e sqlx, com PostgreSQL), é a fonte de verdade partilhada e aplica as regras de acesso de cada perfil. A variante `demo` faz o papel do servidor no próprio telemóvel, com as mesmas regras, e serve para demonstrar a aplicação sem rede nem contas.

## 2. Requisitos e funcionalidades

### 2.1 Requisitos funcionais

A coluna «Desde» indica a entrega em que cada funcionalidade apareceu. As de 27/10 e 08/11 estão descritas no relatório de 08/11.

| # | Requisito | Desde | Estado |
|---|---|---|---|
| RF1 | Entrar com e-mail e palavra-passe; mudar a palavra-passe temporária no primeiro acesso | 08/11 | concluída |
| RF2 | Criar uma conta de cidadão (variante `full`) | 06/12 | concluída |
| RF3 | Reportar uma avaria numa máquina, com descrição, gravidade, fotos, áudio e localização, sem rede | 27/10 | concluída |
| RF4 | Reportar um problema no espaço público, com categoria, morada, localização obrigatória e fotos, encaminhado para a entidade pública da área | 06/12 | concluída |
| RF5 | Antes de reportar, ver se o problema já foi reportado ali perto | 06/12 | não implementada |
| RF6 | «Também me afeta», uma vez por cidadão e ocorrência | 06/12 | concluída |
| RF7 | Triagem: a assistência que trata a ocorrência atribui-lhe a gravidade, registada no histórico | 06/12 | concluída |
| RF8 | Atribuir um técnico, mudar o estado e acrescentar atualizações ao histórico | 08/11 | concluída |
| RF9 | Editar a própria ocorrência; eliminar uma ainda não enviada, com confirmação | 08/11 | concluída |
| RF10 | Mapa das ocorrências visíveis ao perfil, com filtros (em aberto, por triar, sem técnico), cartão de resumo e navegação até ao local | 06/12 | concluída |
| RF11 | Mapa sem rede: os marcadores sobre um fundo liso, com aviso | 06/12 | concluída |
| RF12 | Procurar uma morada no mapa | 06/12 | não implementada |
| RF13 | Máquinas com localização, mostradas no mapa | 06/12 | parcial: vem dos dados de exemplo e do servidor; o formulário de nova máquina não a pede |
| RF14 | «As minhas participações» do cidadão, com a cronologia do estado | 06/12 | parcial: estão na lista de ocorrências, junto com as restantes públicas |
| RF15 | Contas da organização, clientes e máquinas, criados pelos gestores e pela assistência | 08/11 | concluída |
| RF16 | Notificações quando o estado muda | 27/10 | não implementada |
| RF17 | Identificar a máquina por código QR | 27/10 | não implementada |

### 2.2 Requisitos não funcionais

| Requisito | Como é cumprido |
|---|---|
| Funcionar sem rede | Room como fonte de verdade; reportar, editar e atualizar funcionam offline e são enviados depois (secção 4.3) |
| Privacidade | um cidadão vê as ocorrências públicas sem o nome de quem as reportou nem o histórico interno; ao sair da conta, a base de dados local e os anexos são apagados (secção 4.5) |
| Segurança | palavras-passe com Argon2 no servidor; tokens JWT de acesso e de renovação; as regras de acesso são aplicadas no servidor |
| Compatibilidade | Android 10 (API 29) ou superior; ecrãs de várias dimensões, com listas e formulários com scroll |
| Usabilidade | Material 3, português e inglês, modo claro e escuro; o separador inicial depende do perfil |
| Eficiência | fotos reduzidas a 1600 px no lado maior antes de enviar; ocorrências descarregadas por páginas, a partir do último cursor |
| Manutenção | MVVM e um Repository único; regras do mapa em funções puras, testadas na JVM |

### 2.3 Alterações relativamente à proposta inicial

A proposta desta versão é o diagrama da estrutura e design de 03/12 (`docs/wireframe.pdf`), feito sobre o âmbito do MVP definido a 27/10. Em relação a essa proposta:

- **Reportar num só formulário, em vez de três passos.** O formulário de ocorrência ganhou as secções do espaço público (categoria e morada), e a localização passou a ser obrigatória sem máquina. O passo «já foi reportado?» ficou por fazer. Em parte, o mapa cobre-o: o cidadão começa no mapa, vê os problemas abertos à sua volta e pode apoiar um deles com «também me afeta».
- **«As minhas participações» não tem separador próprio.** O cidadão tem os mesmos três separadores que o operador (Ocorrências, Mapa e Máquinas) e começa no mapa. As suas participações aparecem na lista de ocorrências.
- **Filtros do mapa.** O cidadão tem só «em aberto». A assistência e os gestores têm também «por triar» e «sem técnico», que são as perguntas do seu trabalho. A pesquisa de moradas ficou por fazer.
- **Mapa com MapLibre e OpenFreeMap.** Não precisam de chave de API nem de conta, e os dados são abertos (OpenStreetMap).
- **Do MVP de 27/10**, as notificações e a identificação por código QR passaram para trabalho futuro, porque as entregas seguintes deram prioridade à sincronização, aos vários perfis e ao espaço público.
- **Alojamento.** O estudo de alojamento (`docs/alojamento-bd.pdf`) escolheu o Neon para a base de dados. Na versão entregue, a variante `full` liga-se por omissão a um servidor local (`10.0.2.2:8090`, o computador visto do emulador), e o endereço de um servidor alojado passa-se na compilação (`-Pfixtag.apiUrl`).

## 3. Ideia e arquitetura

### 3.1 Principais ecrãs e fluxo de navegação

A aplicação tem duas Activities. A `LoginActivity` trata da sessão: na variante `demo`, escolhe-se o tipo de utilizador e um perfil de exemplo; na `full`, entra-se com e-mail e palavra-passe, cria-se uma conta de cidadão, ou muda-se a palavra-passe temporária. A `MainActivity` tem uma barra de navegação inferior, cujos separadores dependem do perfil, e os detalhes e formulários abrem por cima dela.

| Perfil | Separadores | Começa em |
|---|---|---|
| Cidadão | Ocorrências, Mapa, Máquinas | Mapa |
| Operador do cliente | Ocorrências, Mapa, Máquinas | Máquinas |
| Técnico | Ocorrências, Mapa, Máquinas | Ocorrências |
| Assistência | os mesmos e Membros (contas de técnicos); Organizações, só no fabricante | Ocorrências |
| Gestor | os mesmos e Membros (contas da organização); Organizações, só no fabricante | Ocorrências |

<figure><img src="img/final-wireframe-estrutura.png" alt="Estrutura da aplicação"><figcaption>Figura 1. Estrutura da aplicação e navegação de cada perfil, na proposta de 03/12 (docs/wireframe.pdf, página 1). A laranja, o que é novo nesta versão. As diferenças para a versão entregue estão na secção 2.3.</figcaption></figure>

### 3.2 Wireframes

O diagrama de 03/12 tem sete páginas: estrutura, sessão, o cidadão a reportar, o mapa de cada perfil, a gestão de ocorrências, máquinas e contas, e um guia visual com cores, tipografia e componentes. Os ecrãs foram desenhados a partir do código e das capturas da versão de 08/11, por isso seguem o Material 3 da aplicação. As duas páginas com mais novidades, a do cidadão e a do mapa, estão no anexo C (figuras 3 e 4).

Na aplicação, o mapa segue a figura 4. Para a assistência e os gestores, cada marcador tem a cor da gravidade, com uma cor própria enquanto não houver triagem. Para os cidadãos, a cor é a do estado, porque a gravidade é uma decisão interna da entidade. As ocorrências no mesmo local partilham um marcador, com o número delas e a cor da mais grave. Tocar num marcador abre um cartão, com «Ver detalhe» e «Navegar», que abre a aplicação de navegação do telemóvel. As ocorrências sem localização não aparecem no mapa, e um aviso indica quantas são.

### 3.3 Modelo de dados

<figure class="diagram"><img src="img/modelo-dados-v4.svg" alt="Modelo de dados"><figcaption>Figura 2. Tabelas do Room (esquema na versão 4), sem as colunas sync_status. A fundo laranja, o que mudou desde 08/11; a tracejado, uma referência sem chave estrangeira no Room. As tabelas técnicas Auth e sync_state não estão representadas.</figcaption></figure>

O modelo da aplicação segue o do servidor (`docs/diagrams/er_diagram.html`), com três mudanças nesta versão:

- **Organização:** um terceiro tipo, `entidade_publica`, com uma área circular (centro e raio). Uma entidade pública trata os problemas reportados na sua área e pode ter equipamentos, como um parquímetro, tal como um cliente tem máquinas.
- **Utilizador:** o perfil `cidadao`, o único sem organização.
- **Ocorrência:** a máquina passa a ser opcional. Sem máquina, a ocorrência é do espaço público, tem categoria e morada, e a localização é obrigatória. A gravidade fica vazia até à triagem, que é uma atualização com `new_severity`, como já eram a mudança de estado e a atribuição de um técnico. `supports` e `supported_by_me` guardam o número de apoios e se o utilizador é um deles.

No servidor, os apoios estão na tabela `incident_supports`, com um cidadão por ocorrência. O telemóvel recebe só o número e se o próprio utilizador apoia. A tabela `incident_support` do Room só é usada na variante `demo`, em que o telemóvel faz o papel do servidor.

### 3.4 Camadas e MVVM

```
Fragment ──observa StateFlow──▶ ViewModel ──▶ Repository ──▶ Room (fonte de verdade)
    ◀──── ações do utilizador ────┘               │
                                                  └─▶ SyncScheduler ─▶ WorkManager ─▶ SyncWorker ─▶ API
```

A aplicação segue o MVVM do guia de arquitetura do Android:

- **Interface.** O fragmento observa o estado que o ViewModel expõe num `StateFlow` e passa-lhe as ações do utilizador. Não valida dados nem acede à base de dados.
- **Lógica.** O ViewModel guarda o estado do ecrã, que sobrevive a rotações, valida os formulários e decide que erro mostrar. A lógica que não precisa do Android fica em funções puras, fora do ViewModel. Por exemplo, a construção dos marcadores do mapa (`pinsOf`, em `MapViewModel.kt`) é testada na JVM, em `MapPinsTest`.
- **Dados.** O `Repository` é o único que fala com o Room e com a API, e decide, conforme a variante, se uma operação fica no telemóvel ou passa pelo servidor. É criado uma só vez, na `Application`, e chega aos ViewModels pelo construtor, através de fábricas.

O mapa reaproveita esta separação: o `MapViewModel` parte da mesma consulta que a lista de ocorrências (`observeIncidents`), por isso as regras de visibilidade de cada perfil valem para os dois sem serem repetidas.

## 4. Implementação

### 4.1 Linguagem e bibliotecas

A aplicação está escrita em Kotlin, com `minSdk` 29 e `targetSdk` 37.

| Biblioteca | Para quê |
|---|---|
| Room | base de dados local, com relações, transações e consultas que devolvem `Flow` |
| WorkManager | sincronização em segundo plano, só com rede |
| Kotlin Coroutines e Flow | operações assíncronas e listas que se atualizam sozinhas |
| Navigation | navegação entre fragmentos, com dois grafos (sessão e área principal) |
| Material Components | interface em Material 3 |
| Retrofit, OkHttp e Gson | pedidos à API e conversão de JSON |
| DataStore (Preferences) | perfil escolhido na variante `demo` |
| Play Services Location | localização das ocorrências |
| MapLibre Android | mapa, com o estilo e os dados da OpenFreeMap |
| Coil | fotos dos anexos |

O servidor está em Rust, com Axum 0.8, sqlx 0.9 e PostgreSQL 17, Argon2 para as palavras-passe e `jsonwebtoken` para os tokens.

### 4.2 Activities, Fragments e View Binding

As duas Activities (secção 3.1) alojam 14 fragmentos, um por ecrã, e dois `DialogFragment` para escolher uma máquina ou uma organização. Os diálogos recebem a seleção inicial num `Bundle` (`newInstance`), e não no construtor, para o Android os conseguir recriar depois de uma rotação.

O View Binding está ativo no projeto, mas só a `LoginActivity` o usa. Os fragmentos obtêm as vistas com `findViewById` no `onViewCreated`. Passá-los para View Binding fica como melhoria (secção 7).

### 4.3 Persistência local e online

| Onde | O que guarda |
|---|---|
| Room (SQLite), versão 4 | organizações, utilizadores, máquinas, ocorrências, atualizações, anexos, apoios (`demo`), tokens (`Auth`) e o cursor da sincronização (`sync_state`) |
| Ficheiros internos | fotos e áudio, em `files/attachments/` |
| DataStore | o perfil escolhido, na variante `demo` |
| PostgreSQL, através da API | os dados partilhados entre telemóveis, na variante `full` |

A base de dados local usa `fallbackToDestructiveMigration`. Nenhum telemóvel tem dados que não se possam recriar: na `demo`, os dados de exemplo voltam a ser criados, e na `full`, a sincronização volta a descarregar tudo. No servidor, as migrações do sqlx (`0001` a `0003`) correm sempre que a API arranca.

Cada registo criado no telemóvel tem um `sync_status` (`Pending`, `Synced` ou `Failed`) e um UUID gerado no próprio telemóvel. O `SyncWorker` envia primeiro o que está pendente, pela ordem das chaves estrangeiras (organizações, máquinas, ocorrências, atualizações e anexos), em pedidos `PUT` idempotentes: repetir um envio não cria duplicados. Depois descarrega o que mudou, com as ocorrências por páginas, a partir do cursor guardado em `sync_state`.

### 4.4 API remota, serviços e trabalho assíncrono

- **API REST.** O Retrofit faz os pedidos, e um `Authenticator` do OkHttp renova o token de acesso quando expira e repete o pedido. As novas rotas desta versão são `POST /citizens` (registo de cidadão) e `PUT` e `DELETE /incidents/{id}/support` («também me afeta»). A triagem segue no envio das atualizações, com `new_severity`.
- **WorkManager.** Uma sincronização única, pedida depois de cada escrita, e outra periódica, a cada 15 minutos, ambas só com rede. Quando falham, o WorkManager volta a tentar com intervalos cada vez maiores.
- **Corrotinas e Flow.** Os pedidos e as escritas correm em corrotinas, fora da thread principal. Os DAO devolvem `Flow`, e a interface atualiza-se quando a sincronização muda os dados.
- **Localização.** `getCurrentLocation` do `FusedLocationProviderClient`, pedida só quando o utilizador a quer juntar à ocorrência. Pode não devolver nenhuma posição (GPS desligado), e a aplicação avisa o utilizador.
- **Mapa.** O MapLibre descarrega o estilo e os mosaicos da OpenFreeMap e guarda-os em cache. Sem rede e sem cache, a aplicação muda para um estilo local, um fundo liso com os marcadores, e mostra um aviso.

### 4.5 Permissões, segurança e privacidade

| Permissão | Para quê | Quando é pedida |
|---|---|---|
| `CAMERA` | fotos dos anexos | ao tirar a primeira foto |
| `RECORD_AUDIO` | gravações de áudio | ao gravar |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | localização da ocorrência | ao tocar em obter localização |
| `INTERNET` | API e mapa | concedida na instalação |
| `ACCESS_LOCAL_NETWORK` | chegar ao servidor local em `10.0.2.2` | declarada no manifesto |

**Segurança.** O servidor guarda as palavras-passe com Argon2 e emite um token de acesso e um de renovação. As contas criadas por um gestor recebem uma palavra-passe temporária, que tem de ser mudada no primeiro acesso. O que cada perfil vê e pode fazer é decidido no servidor, por perfil, e as consultas do Room repetem as mesmas regras, para a variante `demo` mostrar o mesmo. A configuração de rede só aceita HTTP sem cifra para `10.0.2.2`, o servidor de desenvolvimento, por isso um servidor alojado tem de usar HTTPS.

**Privacidade.** Um cidadão vê as ocorrências públicas sem o nome de quem as reportou e sem o histórico interno da entidade. Só vê o histórico das suas próprias ocorrências. Ao sair da conta, a sincronização é cancelada e a base de dados local e os anexos são apagados, para a conta seguinte no mesmo telemóvel não ver os dados da anterior. A cópia de segurança do Android está desativada (`allowBackup="false"`). O estudo de alojamento põe a base de dados na União Europeia, pelo RGPD, porque passa a ter nomes, e-mails e localizações de cidadãos.

### 4.6 Principais decisões técnicas

**Encaminhar o problema para a entidade da área.** Uma entidade pública tem um centro e um raio. O problema vai para a entidade cuja área contém o ponto e, se as áreas se sobrepuserem, para a do centro mais próximo. O servidor decide quando recebe a ocorrência; o telemóvel faz a mesma conta para guardar e mostrar a ocorrência enquanto ela não é enviada. Se nenhuma área contiver o ponto, o formulário mostra o erro no campo da localização.

```kotlin
return db.getOrganizationDao().getPublicEntities()
    .mapNotNull { entity -> entity.distanceInArea(latitude, longitude)?.let { entity to it } }
    .minByOrNull { (_, distance) -> distance }
    ?.first
```

**A visibilidade numa só consulta.** Cada perfil dá um conjunto de filtros (cliente, fabricante, técnico, cidadão), e cada filtro que não é `null` restringe a lista. O cidadão acrescentou uma condição: as suas ocorrências e todas as das entidades públicas. A lista e o mapa usam a mesma consulta.

```sql
AND (:citizen IS NULL OR author_id = :citizen OR organization_id IN (
        SELECT id FROM organization WHERE kind = 'EntidadePublica'))
```

**A triagem é uma atualização.** Em vez de editar a gravidade da ocorrência, a assistência acrescenta uma atualização com `new_severity`. O histórico fica com quem fez a triagem e quando, e a triagem não entra em conflito com o autor, que pode estar a editar a descrição offline.

**«Também me afeta» só com rede.** É a única ação do cidadão que não funciona offline. O número de apoios tem de contar cada cidadão uma só vez, e só o servidor conhece os apoios de todos. Sem rede, a aplicação avisa e não muda nada.

**Marcadores agrupados por local.** As máquinas de uma instalação partilham a localização, e marcadores no mesmo ponto escondiam-se uns aos outros. As ocorrências cujas coordenadas são iguais até à quarta casa decimal, cerca de 11 m, partilham um marcador:

```kotlin
placed.groupBy { (place, _) -> (place.first * 10_000).roundToLong() to (place.second * 10_000).roundToLong() }
```

## 5. Organização do trabalho coletivo

### 5.1 Distribuição das tarefas

O mini-projeto foi feito individualmente, por isso as tarefas foram distribuídas no tempo, por entrega, e não entre pessoas:

| Período | Branch | Trabalho |
|---|---|---|
| 05/10 a 27/10 | `entrega-10-27` | estrutura do projeto, Room, ecrãs principais, variante `demo`, protocolo experimental |
| 28/10 a 08/11 | `entrega-11-08` | vários clientes e fabricantes, API, sincronização, atribuição de técnicos, contas |
| 09/11 a 03/12 | `entrega-12-06` | planeamento: alterações à API, diagrama da estrutura e design, estudo de alojamento |
| 03/12 a 06/12 | `entrega-12-06` | cidadãos, espaços públicos, triagem, «também me afeta», mapa, testes e este relatório |

### 5.2 Responsabilidades e contributos

| Quem | Contributo |
|---|---|
| Hugo Carvalho | definição do problema e dos requisitos; toda a aplicação Android; decisões de arquitetura; testes da aplicação; revisão de todos os documentos |
| Claude (Anthropic), através do Claude Code | o servidor (`backend/`): código, testes e documentação da API, como declarado ao docente; revisões do código Android, com explicações e excertos; modelos dos documentos (anexo B) |

### 5.3 Utilização do Git e do GitHub

O código está num único repositório no GitHub, com a aplicação (`android/`), o servidor (`backend/`), a documentação (`docs/`) e os APK (`apk/`). Os APK ficam no repositório porque excedem o limite de tamanho do Moodle. Cada entrega tem a sua branch (`entrega-10-27`, `entrega-11-08` e `entrega-12-06`), por isso cada versão entregue pode ser consultada tal como foi entregue. A primeira entrou na `master` por pull request. Dentro de cada branch, os commits marcam pontos estáveis («checkpoint») ou separam o servidor da aplicação («backend fixes», «data layer changes…»).

### 5.4 Estratégia de integração

A integração entre a aplicação e o servidor é a parte mais sensível, porque mudam em conjunto. O contrato entre os dois está escrito em três sítios: a especificação OpenAPI (`docs/api/openapi.json`), gerada a partir do código do servidor; o `backend/README.md`, com o protocolo de sincronização e as regras de acesso de cada perfil; e os dados de exemplo, que são os mesmos no servidor e na variante `demo`. Uma alteração ao servidor só entrava com a formatação, o `clippy` e os testes de integração a passar. Do lado da aplicação, as duas variantes tinham de compilar, e os testes de `DemoSeedRulesTest` e `DemoSeedTest` confirmam que a `demo` mostra a cada perfil o mesmo que o servidor.

### 5.5 Ferramentas de comunicação e coordenação

Sem outros elementos no grupo, a coordenação foi entre o autor e a ferramenta de IA, no Visual Studio Code, com o Claude Code. Os pedidos e as decisões ficaram registados nos documentos do repositório, em particular no `backend/README.md`, que funciona como a especificação que as duas partes seguem. A comunicação com o docente e as entregas foram feitas pelo Moodle.

### 5.6 Dificuldades de colaboração

- **Trabalhar sozinho num âmbito pensado para um grupo.** Não havia como dividir o trabalho nem quem revisse o código. As revisões feitas com IA cobriram parte disso e encontraram, por exemplo, dados de uma conta que ficavam visíveis à conta seguinte no mesmo telemóvel, e diálogos que fechavam a aplicação depois de rodar o ecrã.
- **Manter a aplicação e o servidor alinhados.** Um campo novo no servidor obriga a mudar o DTO, a entidade do Room, o mapeamento, os dados de exemplo da `demo` e, às vezes, a consulta de visibilidade. Escrever o contrato antes de mexer no código (secção 5.4) evitou a maior parte das divergências.
- **Dados de desenvolvimento.** Alterar uma migração do servidor já aplicada impede a API de arrancar na base de dados de desenvolvimento, porque o sqlx confirma a soma de verificação de cada migração. Como ainda não há dados reais, a solução foi recriar a base de dados e voltar a inserir os dados de exemplo.

## 6. Testes e resultados

### 6.1 Estratégia de testes

| Nível | Testes | O que verifica |
|---|---|---|
| Unitários (JVM) | `DemoSeedRulesTest` (6), `MapPinsTest` (4), exemplo (1) | que os dados de exemplo cumprem as regras do domínio (por exemplo, só cidadãos apoiam, e não as suas próprias ocorrências); que os marcadores do mapa e os filtros estão certos |
| Instrumentados | `DatabaseTest` (3), `DemoSeedTest` (4), exemplo (1) | os DAO do Room e que cada perfil vê, na `demo`, o que o servidor lhe enviaria |
| Servidor | 25 testes de integração, 1 unitário | cada rota da API contra um PostgreSQL real, numa base de dados nova por teste, incluindo as regras de acesso de cada perfil |
| Manuais | os casos da secção 6.3 | o percurso completo, nas duas variantes |

### 6.2 Dispositivos e emuladores

Os testes manuais correram no emulador do Android Studio (Medium Phone, API 37, x86_64), onde já tinham corrido os testes instrumentados na entrega de 08/11. Os casos do cidadão precisam de uma posição dentro da área do Município Demo dos dados de exemplo, um círculo de 15 km à volta do centro do Porto: no emulador, define-se nos controlos avançados (*Extended controls*, *Location*). Na variante `full`, o servidor correu no mesmo computador, com o PostgreSQL num contentor Docker.

### 6.3 Casos normais, situações-limite e erros

| Tipo | Caso | Resultado esperado |
|---|---|---|
| normal | Um cidadão reporta um candeeiro apagado no Porto | a ocorrência vai para o Município Demo, «por triar», e aparece no mapa da assistência a cinzento |
| normal | A assistência faz a triagem e atribui um técnico; o técnico resolve | o histórico regista as três atualizações; com o filtro «em aberto», o marcador desaparece |
| normal | Outro cidadão abre a mesma ocorrência e toca em «também me afeta» | o número de apoios sobe um, e o mesmo cidadão não pode apoiar duas vezes |
| limite | Reportar fora da área de qualquer entidade pública | erro no campo da localização; nada é guardado |
| limite | Várias ocorrências no mesmo local | um só marcador, com o número de ocorrências; tocar nele deixa escolher qual abrir |
| limite | Ocorrências sem localização | não aparecem no mapa; um aviso indica quantas são |
| limite | Mapa sem rede nem cache | fundo liso com os marcadores e um aviso |
| limite | Reportar sem rede, na `full` | a ocorrência fica guardada como pendente e é enviada quando houver rede |
| erro | «Também me afeta» ou criar conta de cidadão sem rede | mensagem de falta de ligação; nada muda |
| erro | GPS desligado ao pedir a localização | mensagem a indicar que não foi possível obter a posição |
| erro | O servidor recusa um anexo (tamanho ou tipo) | o anexo fica `Failed` e deixa de ser enviado; os restantes seguem |
| erro | Token expirado, ou renovação recusada | renova e repete o pedido; se a renovação falhar, a sincronização pára até voltar a entrar |

### 6.4 Resultados obtidos e limitações identificadas

A 06/12/2026, as variantes `demo` e `full` compilam (`assembleDemoDebug` e `assembleFullDebug`), e os 11 testes unitários passam nas duas (`testDemoDebugUnitTest` e `testFullDebugUnitTest`). No servidor, `cargo fmt` e `clippy` não indicam nada, e os 25 testes de integração e o teste unitário passam.

Limitações identificadas:

- Os mosaicos do mapa precisam de rede da primeira vez; depois, ficam em cache.
- «Também me afeta» e a criação de contas precisam de rede (secção 4.6).
- Os tokens ficam na base de dados local sem cifra adicional.
- A migração do Room é destrutiva: o que estiver por enviar perde-se quando o esquema muda.
- Uma alteração enviada que o servidor recuse por um erro do pedido (4xx) fica pendente, e é enviada outra vez em cada sincronização.

## 7. Conclusões e trabalho futuro

### 7.1 Grau de cumprimento dos objetivos

Os seis objetivos desta versão foram cumpridos. Os cidadãos criam conta, reportam problemas que seguem para a entidade da área e apoiam os dos outros. A assistência faz a triagem e atribui técnicos. O mapa mostra a cada perfil o que lhe é permitido, também sem rede. Dos 17 requisitos funcionais, 11 estão concluídos, 2 parciais e 4 não foram implementados (secção 2.1). Os não implementados são melhorias ao percurso principal, não partes dele.

### 7.2 Conhecimentos técnicos adquiridos

- **Kotlin, corrotinas e Flow**, e o modo como um `StateFlow` liga o ViewModel à interface. Por exemplo, um `StateFlow` não volta a emitir um valor igual ao atual, e isso obrigou a comparar o estado dos formulários por identidade.
- **Room e SQLite**: relações, transações e consultas reativas, e armadilhas como um UUID guardado como texto nunca ser igual ao mesmo UUID passado como BLOB.
- **Sincronização offline-first**: identificadores gerados no cliente, envios idempotentes, ordem das chaves estrangeiras, cursores e novas tentativas com o WorkManager.
- **Ciclo de vida do Android**: fragmentos e diálogos recriados depois de uma rotação ou de o sistema terminar o processo, e permissões pedidas no momento em que são precisas.
- **Mapas**: MapLibre, fontes GeoJSON, camadas com cores calculadas a partir das propriedades, e um estilo alternativo para quando não há rede.

### 7.3 Limitações da aplicação

Além das da secção 6.4, a aplicação não envia notificações, por isso o cidadão só vê as mudanças de estado quando a abre. A API ainda corre localmente, e as fotos ficam no disco da API, o que obriga a uma alteração antes de a alojar num serviço sem disco permanente.

### 7.4 Melhorias e funcionalidades futuras

- Alojar a API e a base de dados no Neon, como escolhido no estudo de alojamento, e guardar as fotos na base de dados ou num serviço compatível com S3.
- Notificações das mudanças de estado (Firebase Cloud Messaging).
- O passo «já foi reportado?»: antes de criar, mostrar os problemas abertos num raio de algumas dezenas de metros.
- Pesquisa de moradas no mapa e localização no formulário de máquinas.
- Identificar a máquina por código QR.
- Migrações explícitas do Room, tokens guardados com o Android Keystore e View Binding em todos os fragmentos.

## Referências

- Android Developers. *Guide to app architecture*. <https://developer.android.com/topic/architecture>
- Android Developers. *Save data in a local database using Room*. <https://developer.android.com/training/data-storage/room>
- Android Developers. *Task scheduling with WorkManager*. <https://developer.android.com/develop/background-work/background-tasks/persistent>
- Android Developers. *Kotlin flows on Android*. <https://developer.android.com/kotlin/flow>
- Android Developers. *Navigation*. <https://developer.android.com/guide/navigation>
- Android Developers. *Request location permissions*. <https://developer.android.com/develop/sensors-and-location/location/permissions>
- Android Developers. *View binding*. <https://developer.android.com/topic/libraries/view-binding>
- MapLibre. *MapLibre Native for Android*. <https://maplibre.org/maplibre-native/android/api/>
- OpenFreeMap. <https://openfreemap.org/>
- Square. *Retrofit*. <https://square.github.io/retrofit/>
- Tokio. *Axum*. <https://docs.rs/axum/>
- *SQLx*. <https://docs.rs/sqlx/>
- Neon. *Neon documentation*. <https://neon.tech/docs>
- FixTag. *Protocolo experimental: persistência local e funcionamento offline*, 27/10/2026 (`docs/protocolo-experimental.pdf`).
- FixTag. *Relatório do trabalho prático*, 08/11/2026 (`docs/report/relatorio.pdf`).
- FixTag. *Diagrama da estrutura e design* e *Alojamento da base de dados*, 03/12/2026 (`docs/wireframe.pdf`, `docs/alojamento-bd.pdf`).

## Anexo A. Documentos e como experimentar

| Documento | Onde |
|---|---|
| Diagrama da estrutura e design (7 páginas) | `docs/wireframe.pdf` |
| Estudo de alojamento da base de dados | `docs/alojamento-bd.pdf` |
| Diagrama entidade-relação do servidor | `docs/diagrams/er_diagram.html` |
| Especificação da API (OpenAPI) | `docs/api/openapi.json` |
| Servidor: arranque, contas de exemplo, regras de acesso | `backend/README.md` |

| | Variante `demo` | Variante `full` |
|---|---|---|
| Build variant | `demoDebug` | `fullDebug` |
| Servidor | não precisa | a API da pasta `backend/`, com as instruções do `backend/README.md` |
| Entrar | escolher um dos 19 perfis de exemplo | e-mail e palavra-passe das contas do `backend/README.md`, ou criar uma conta de cidadão |
| Localização do emulador | no Porto, para reportar como cidadão | no Porto, para reportar como cidadão |

## Anexo B. Utilização de IA e de código externo

Ferramenta: Claude (Anthropic), através do Claude Code.

| Parte | O que foi gerado | Onde |
|---|---|---|
| Servidor | todo o código, os testes e a documentação da API, como declarado ao docente | `backend/`, `docs/api/` |
| Aplicação | revisões do código, explicações e excertos sobre a passagem para vários clientes e fabricantes, a filtragem por perfil e, nesta versão, a sessão, os diálogos e a localização; o código foi integrado e adaptado pelo autor | `data/`, `ui/` |
| Documentos | estrutura, formatação, scripts de exportação e diagramas; este relatório foi redigido com apoio da ferramenta, a partir do código, dos documentos anteriores e das decisões do autor, e revisto pelo autor | `docs/` |

Ao longo do último ano e meio, quer a nível pessoal que a nível profissional tenho vindo a olhar para este tipo de ferramentas (IA), como muito mais do que um mero chatbot. Por vezes aplico uma dinâmica de colega de equipa como se fosse alguém com quem estivesse a programar em par, por vezes recorro de modo a descobrir onde está o bug, outras vezes dá jeito simplesmente poder trocar ideias de forma objetiva.

Neste caso aplicam-se todas as opções, mas de maneira diferente daquilo que tem sido o meu uso normal deste tipo de ferramentas. O objetivo traçado desde início tinha sido: o Claude ficava responsável pelo desenvolvimento da API porque esta tecnicamente fica fora do âmbito da disciplina, a tecnologia escolhida para a mesma foi de acordo com a minha experiência dado que, entre projetos pessoais e profissionais, já tenho vários anos de experiência com Rust e algumas das bibliotecas escolhidas nesse lado.

Do lado da aplicação, escolhi propositadamente o Kotlin porque a minha experiência passada com Android tinha sido exclusivamente Java e React/Native, como nem sempre consegui encontrar explicações sobre o que procurava em motores de busca, acabei por recorrer ao Claude para me ajudar a perceber onde estava o problema em questão, ou para conseguir chegar ao objetivo em mente mais rapidamente.

Todo o código gerado que tenha sido usado foi testado e estudado de acordo com o objetivo do trabalho de modo a ser compreendido.

As bibliotecas externas da aplicação estão na secção 4.1. Os dados do mapa são do OpenStreetMap, servidos pela OpenFreeMap.

## Anexo C. Wireframes do cidadão e do mapa

<figure><img src="img/final-wireframe-cidadao.png" alt="Wireframe do cidadão"><figcaption>Figura 3. O cidadão: mapa inicial e reportar um problema (docs/wireframe.pdf, página 3).</figcaption></figure>

<figure><img src="img/final-wireframe-mapa.png" alt="Wireframe do mapa"><figcaption>Figura 4. O mapa de cada perfil: cores por gravidade, filtros e cartão de resumo (docs/wireframe.pdf, página 4).</figcaption></figure>
