# FixTag

Registo e acompanhamento de avarias em máquinas industriais e de problemas no espaço público, do registo à resolução, mesmo sem rede.

Devido a limites de tamanho na submissão do trabalho no Moodle, os APKs das variantes Demo e Full (que requer o [backend](backend/README.md)), encontram-se no repositório em [apk-demo-debug](apk/app-demo-debug.apk) e [apk-full-debug](apk/app-full-debug.apk). O APK Full liga-se a `http://10.0.2.2:8090`, ou seja, a um servidor no mesmo computador que o emulador.

O relatório final está em [`docs/report/relatorio-final.pdf`](docs/report/relatorio-final.pdf).

## Âmbito final do MVP

Dentro: ocorrência numa máquina com descrição, gravidade, fotos, áudio e localização; funcionamento offline com sincronização; perfis de cliente, fabricante, entidade pública e cidadão; problemas no espaço público reportados por cidadãos, com triagem pela entidade pública e «também me afeta»; mapa das ocorrências de cada perfil.

Fora (trabalho futuro): identificação por QR, notificações de mudança de estado, pedido de peças, garantia, integração com software de gestão de pedidos, leitura de códigos de erro do controlador, etc.

## Como experimentar (variante demo)

A variante `demo` funciona sem servidor e sem credenciais: os dados de exemplo são criados no dispositivo na primeira utilização.

1. Abrir a pasta `android/` no Android Studio.
2. Em *Build Variants*, escolher `demoDebug`.
3. Correr num emulador ou dispositivo com Android 10 (API 29) ou superior.
4. Escolher o tipo de utilizador: **Cidadão**, **Cliente**, **Fabricante** ou **Entidade pública**.
5. Escolher um dos perfis de exemplo desse tipo.
6. Para reportar como cidadão, pôr a localização do emulador no Porto (ver abaixo).

## Como experimentar (variante full)

A variante `full` funciona com servidor e com credenciais: os dados de exemplo são inseridos na instância PostgreSQL e o servidor aplica as regras de acesso de cada perfil.

1. Abrir a pasta `android/` no Android Studio.
2. Em *Build Variants*, escolher `fullDebug`.
3. Correr num emulador ou dispositivo com Android 10 (API 29) ou superior.
4. Preparar e arrancar o servidor, de acordo com o [README.md](backend/README.md) do backend.
5. Entrar com uma das contas de exemplo do [README.md](backend/README.md) (palavra-passe `fixtag123`), ou tocar em **Criar conta de cidadão**.
6. Para reportar como cidadão, pôr a localização do emulador no Porto (ver abaixo).

**Localização do emulador.** Um problema no espaço público vai para a entidade pública cuja área contém o local. Nos dados de exemplo, a única é o Município Demo, um círculo de 15 km à volta do centro do Porto. No emulador, em *Extended controls* → *Location*, escolher um ponto no Porto (por exemplo, `41.1496, -8.6109`). Fora dessa área, o formulário recusa o problema.

## Funcionalidades

O protocolo experimental do tema 3 está em [`docs/protocolo-experimental.pdf`](docs/protocolo-experimental.pdf), em ambos os casos acima, grande parte do que está descrito no protocolo mantém-se.

Acrescentadas em 08/11:
- Adição de dados de localização GPS a uma Ocorrência.
- Atribuição de Ocorrências aos Técnicos de uma Organização por parte dos membros da mesma cuja função seja de Assistência ou Gestor.
- Como Gestor de uma organização Cliente ou Fabricante, a adição de Membros à mesma (requer o servidor).
- Como Gestor de uma organização Fabricante, a criação de organizações Cliente, sendo que os seus Gestores têm a sua conta criada com uma palavra-passe temporária, e ao fazer o login com o mesmo, é pedido que a palavra-passe seja alterada (requer o servidor).

Acrescentadas em 06/12:
- **Cidadãos**, sem organização, com conta própria (na variante full, em *Criar conta de cidadão*). Reportam problemas no espaço público com categoria, morada, localização e fotos, e veem as ocorrências públicas, sem o nome de quem as reportou.
- **Entidades públicas** (por exemplo, um município), com uma área geográfica. Os problemas reportados na área vão para a entidade, cuja Assistência faz a **triagem** (atribui a gravidade) e atribui os seus Técnicos. Uma entidade pública pode também ter equipamentos, cujas avarias vão para o fabricante.
- **«Também me afeta»**: um cidadão apoia um problema que outro já reportou, em vez de o reportar outra vez (na variante full, requer ligação ao servidor).
- **Mapa** das ocorrências que cada perfil pode ver, com filtros (em aberto e, para a Assistência e os Gestores, por triar e sem técnico), as ocorrências no mesmo local agrupadas num só marcador, e um cartão com o detalhe e a navegação até ao local. Sem rede, os marcadores aparecem sobre um fundo liso.

## Entregas

| Data | Branch | Conteúdo |
|---|---|---|
| 27/10 | [entrega-10-27](https://github.com/0xmaiev/FixTag/tree/entrega-10-27) | Tema 3: persistência local e funcionamento offline (variante demo) |
| 08/11 | [entrega-11-08](https://github.com/0xmaiev/FixTag/tree/entrega-11-08) | API, sincronização com WorkManager, atribuição de técnicos |
| 06/12 | [entrega-12-06](https://github.com/0xmaiev/FixTag/tree/entrega-12-06) | Cidadãos, espaços públicos, triagem e mapa de ocorrências |

## Documentação

| Documento | Entrega | Onde |
|---|---|---|
| Relatório do mini-projeto coletivo | 06/12 | [`docs/report/relatorio-final.pdf`](docs/report/relatorio-final.pdf) |
| Diagrama da estrutura e design (wireframes) | 06/12 | [`docs/wireframe.pdf`](docs/wireframe.pdf) |
| Alojamento da base de dados | 06/12 | [`docs/alojamento-bd.pdf`](docs/alojamento-bd.pdf) |
| Diagrama entidade-relação do servidor | 06/12 | [`docs/diagrams/er_diagram.html`](docs/diagrams/er_diagram.html) |
| Relatório do trabalho prático | 08/11 | [`docs/report/relatorio.pdf`](docs/report/relatorio.pdf) |
| Protocolo experimental | 27/10 | [`docs/protocolo-experimental.pdf`](docs/protocolo-experimental.pdf) |
| Apresentação | 27/10 | [`docs/apresentacao.pdf`](docs/apresentacao.pdf) |
| Especificação da API (OpenAPI) | | [`docs/api/openapi.json`](docs/api/openapi.json) |

Os relatórios são gerados a partir do Markdown com `python3 docs/report/exportar.py` (o de 08/11) e `python3 docs/report/exportar.py relatorio-final.md` (o final), no WSL.

## Estrutura do repositório

- `android/`: a app, com as variantes `demo` (sem servidor) e `full` (com a API)
- `apk/`: apks para ambas as variantes, `demo` (sem servidor) e `full` (com a API)
- `backend/`: a API REST (Rust, Axum e PostgreSQL) usada pela variante `full`
- `docs/`: relatórios, protocolo experimental, wireframes, alojamento, especificação da API e diagramas

### Stack

| Camada | Escolha | Porquê |
|---|---|---|
| Linguagem e UI | XML Views + Fragments | Fragments com navegação (grafo XML) |
| Arquitetura | MVVM + Repository (camadas UI e Data) | Separação clara e fácil de documentar |
| Base de dados local | Room | Fonte de verdade da app, base do offline-first |
| Sincronização em background | `WorkManager` | Executa quando há rede, com retries e backoff |
| Câmara | `TakePicture` | Leitura offline, sem depender de serviços externos |
| Localização | `FusedLocationProviderClient` | Posição anexada à ocorrência |
| Mapa | MapLibre + OpenFreeMap | Sem chave de API nem conta, dados abertos (OpenStreetMap) |
| Voz | `MediaRecorder` | Útil para quem trabalha com luvas |
| Rede | `Retrofit` + `OkHttp` + `Gson` | API REST |
| Preferências e sessão | DataStore | Substitui o SharedPreferences |
| Servidor | Rust (Axum, sqlx) + PostgreSQL | Regras de acesso de cada perfil e dados partilhados |

### Estrutura em camadas

```text
Fragment -> ViewModel -> Repository <-> Room (fonte de verdade)
                             |
                             v
                        WorkManager -> API REST (só com rede)
```

O ponto central é que a UI nunca fala com a rede. Lê e escreve sempre na Room, e a sincronização acontece por trás. As exceções são as operações que só o servidor pode decidir: criar contas e organizações, e o «também me afeta», que conta cada cidadão uma só vez.

### Offline-first: como funciona

O utilizador cria a ocorrência, que é gravada na Room com `syncStatus = PENDING` e um `UUID` gerado no cliente.
É agendado um `OneTimeWorkRequest` com a restrição `NetworkType.CONNECTED`, além de uma sincronização periódica a cada 15 minutos.
O worker envia primeiro os dados e depois as fotos (upload em separado), e atualiza o `syncStatus` para `SYNCED` ou `FAILED`.
O UUID do cliente torna o envio idempotente: se o pedido for repetido por falha de rede, o servidor não cria duplicados.
As alterações feitas por outros (estado, triagem, técnico atribuído, apoios) chegam na sincronização seguinte, e a Room é atualizada. As notificações por FCM ficaram para trabalho futuro.

Para conflitos, uma regra simples e defensável é: campos descritivos da ocorrência são editáveis só por quem a criou, a gravidade de um problema reportado por um cidadão e a atribuição só pela assistência, o estado pela assistência e pelo técnico atribuído, e o histórico é só de acrescentar (append-only). Assim quase não há conflitos reais para resolver.

### Modelo de dados

- Organization (id, nome, tipo: cliente, fabricante ou entidade pública, NIF, área da entidade pública: centro e raio)
- User (id, nome, email, role, organizationId: vazio no cidadão)
- Machine (id, serialNumber, model, organizationId, fabricante, latitude, longitude)
- Incident (id, organizationId, machineId: vazio no espaço público, handledBy, autor, descrição, gravidade: vazia até à triagem, estado, categoria, morada, latitude, longitude, apoios, reportedAt, syncStatus)
- Attachment (id, incidentId, tipo, path, syncStatus, fetchStatus)
- IncidentUpdate (id, incidentId, autor, mensagem, novoEstado, novaGravidade, técnico atribuído, data)
- IncidentSupport (incidentId, userId): o «também me afeta»

O diagrama das tabelas da Room está na secção 3.3 do [relatório final](docs/report/relatorio-final.pdf), e o do servidor em [`docs/diagrams/er_diagram.html`](docs/diagrams/er_diagram.html).
