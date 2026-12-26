# PropSell AI backend: beginner guide

This guide takes you from zero to a running backend, then shows you how to connect PostgreSQL, WhatsApp and an AI agent, one small step at a time. Read it in order.

---

## 0. Read this first: what was and was not tested

I built this in a workspace where Maven Central was blocked by the network (every download returned 403). Because of that, **I could not run `mvn compile` or `mvn test` on the Spring parts.** Be clear about what that means:

| Part | Status |
|---|---|
| Business logic: domain, services, rules AI agent, lead scoring, follow ups, visits, workflow, copywriter, extractor, dashboard maths, in memory adapters, seeder, DTO mapper | **Compiled with the Java compiler (Java 17 rules) and run** through a scenario script (about 60 checks, all passing). Several real bugs were found and fixed this way. |
| Spring parts: controllers, JPA entities and adapters, Flyway SQL, WhatsApp and Anthropic adapters, configuration, JUnit tests | **Written carefully but never compiled or run.** Expect to fix a few small errors on your first build. |
| Real PostgreSQL | **Not run.** The SQL uses plain types that work on PostgreSQL and H2, but it is untested. |

So your first job is **Step 3 (run the tests)**. If something fails, Section 15 lists the most likely problems. Fixing them is normal and a good way to learn the code.

The Spring Boot version in `pom.xml` is `3.5.7`. I picked it from memory and could not check for newer ones. If Maven says it cannot find it, or you want the latest patch, change the `<version>` under `<parent>` to the newest `3.5.x` on https://start.spring.io.

---

## 1. The big idea (read once, it makes everything easier)

The code is split into layers. Each layer may only talk to the layer below it, and the bottom layer is made of **interfaces** (called ports) so every outside thing can be replaced.

```
 Frontend (React)         WhatsApp (Meta)        Website chat widget
        |                       |                        |
        v                       v                        v
 +------------------------ web  (controllers) ---------------------+
 |  Receives HTTP, turns JSON into Java objects and back           |
 +------------------------------------------------------------------+
                                |
 +------------------------ service  (business rules) --------------+
 |  ChatService: the main flow. Save buyer message, score the lead, |
 |  ask the AI for a reply, save it, send it.                       |
 |  PropertyService, VisitService, ConversationService, ...         |
 +------------------------------------------------------------------+
                                |  talks only to PORTS (interfaces)
 +------------------------ domain.port  ----------------------------+
 |  PropertyRepository   ConversationRepository   VisitRepository   |
 |  WorkflowRepository   MessagingGateway   AiAgent   FileStorage    |
 +------------------------------------------------------------------+
        ^                    ^                    ^
        | implemented by ADAPTERS (replaceable)   |
 +--------------+   +------------------+   +-------------------+
 | persistence  |   | messaging        |   | ai / storage      |
 | jpa  (SQL)   |   | WhatsApp Cloud   |   | Rules agent       |
 | memory       |   | Website chat     |   | Anthropic (Claude)|
 |              |   | Logging (offline)|   | Local files       |
 +--------------+   +------------------+   +-------------------+
```

**The rule to remember:** `service` never imports anything from `adapter`. That is why you can swap things:

| I want to change... | I change only... |
|---|---|
| PostgreSQL to MySQL or another SQL database | the driver in `pom.xml` and the URL in `application.yml` (Section 11) |
| SQL to MongoDB or anything else | write 4 small classes that implement the `*Repository` interfaces |
| the AI model (Claude, OpenAI, local) | one class that implements `AiAgent` |
| WhatsApp provider (Meta, Twilio, 360dialog) | one class that implements `MessagingGateway` |
| where photos are stored (disk, S3) | one class that implements `FileStorage` |

The `domain` package has no Spring and no database code at all. It is plain Java.

### The path of one WhatsApp message

1. Buyer sends a WhatsApp message. Meta calls `POST /webhooks/whatsapp` (`WhatsAppWebhookController`).
2. The controller checks the signature, parses the JSON (`WhatsAppPayloadParser`) and answers `200` quickly.
3. In the background, `ChatService.handleInbound` runs: it ignores duplicates, finds or creates the conversation, saves the message, updates the lead profile (`LeadScorer`).
4. If the AI is switched on for this chat, it calls the `AiAgent` port. Today that is the rules agent, or Claude when you configure it.
5. The reply is saved, then `OutboundDispatcher` sends it with the `MessagingGateway` for that channel (`WhatsAppCloudGateway`).
6. The CRM screen shows it the next time the frontend loads `GET /api/conversations`.

If the sales agent types a reply in the CRM, `ConversationService.sendAgentMessage` sends it through the same gateway and automatically switches the AI off for that chat. That is the behaviour your frontend already has.

---

## 2. Install the tools (one time)

1. **Java 17 or newer (JDK).** Check with `java -version`. Install Temurin 17 or 21 from https://adoptium.net if needed. The project is set to Java 17 in `pom.xml`.
2. **Maven 3.9 or newer.** Check with `mvn -v`.
3. **An editor.** IntelliJ IDEA Community (best for Java) or VS Code with the "Extension Pack for Java".
4. **Docker Desktop** (only for Section 5, local PostgreSQL). Optional.
5. **curl** for trying the API. It comes with macOS, Linux and Windows 10 and later.

---

## 3. First run and tests (no database needed)

Open a terminal in this folder (the one with `pom.xml`).

**Step 3.1. Compile and run all tests**

```bash
mvn verify
```

The first run downloads libraries and takes a few minutes. You want to see `BUILD SUCCESS`.

If it fails, read Section 15 before anything else, fix the error, and run again.

**Step 3.2. Start the server**

```bash
mvn spring-boot:run
```

It starts on http://localhost:8080 with an in memory database that behaves like PostgreSQL and is filled with the same demo data as your frontend mock files. Data disappears when you stop it. That is expected for now.

**Step 3.3. Try it**

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/api/properties
curl http://localhost:8080/api/conversations
curl http://localhost:8080/api/dashboard
```

Create a property:

```bash
curl -X POST http://localhost:8080/api/properties \
  -H "Content-Type: application/json" \
  -d '{"type":"land","title":"Test Plot","location":"Kandy","priceM":5.5,"perches":10}'
```

Send a bad one to see validation errors (they come back per field, like your form needs):

```bash
curl -X POST http://localhost:8080/api/properties -H "Content-Type: application/json" -d '{"type":"house","title":""}'
```

---

## 4. Pretend to be a WhatsApp buyer (no Meta account needed)

With the server running (`propsell.dev.enabled` is true by default locally):

```bash
curl -X POST http://localhost:8080/api/dev/whatsapp/simulate \
  -H "Content-Type: application/json" \
  -d '{"from":"94771234567","name":"Test Buyer","text":"Hi, is the Kottawa land still available? My budget is around 15 million."}'
```

You get the AI reply back. Now look at the conversation the CRM would show:

```bash
curl "http://localhost:8080/api/conversations?q=Test"
```

You will see the buyer message, the AI reply, a Budget profile line, a matched listing and an activity entry. Send "I need a human to explain the loan" and watch `aiActive` become `false` (a human takeover).

Because WhatsApp is not connected yet, the app uses `LoggingWhatsAppGateway`, which prints `[WhatsApp OFF] would send to ...` in the server log. You have just tested the whole pipeline.

**Website chatbot** (same brain, different channel):

```bash
curl -X POST http://localhost:8080/api/public/chat -H "Content-Type: application/json" \
  -d '{"sessionId":"visitor-abc12345","message":"Hello, do you have a house in Nugegoda?"}'
curl http://localhost:8080/api/public/chat/visitor-abc12345/messages
```

Your website widget generates a random `sessionId` once, keeps it in the browser, and sends every message with it.

---

## 5. Switch to PostgreSQL

Nothing in the Java code changes. You only change configuration.

**Step 5.1. Start PostgreSQL with Docker**

```bash
docker compose up -d
```

(Or install PostgreSQL yourself and create a database `propsell` with user `propsell`, password `propsell`.)

**Step 5.2. Run the app with the postgres profile**

macOS or Linux:

```bash
SEED_DEMO_DATA=true mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Windows PowerShell:

```powershell
$env:SEED_DEMO_DATA="true"; mvn spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

On start, **Flyway** runs `src/main/resources/db/migration/V1__init.sql` and creates the tables. Check them:

```bash
docker compose exec db psql -U propsell -d propsell -c "\dt"
```

Stop and start the app again: your data is still there, because it is in PostgreSQL now. `SEED_DEMO_DATA=true` only loads demo data into an empty database. Leave it off in production.

**How database changes work:** never edit `V1__init.sql` after it has run. To change the schema, add a new file `V2__describe_change.sql`, for example `ALTER TABLE properties ADD COLUMN bathrooms_note VARCHAR(200);`. Flyway runs only new files.

---

## 6. Tour of the code

```
src/main/java/com/propsell
  domain/
    model/      Property, Conversation, Message, Visit, Workflow ... (plain Java, no frameworks)
    port/       The interfaces: PropertyRepository, AiAgent, MessagingGateway ...
    error/      NotFoundException, ValidationException, ConflictException
  service/      Business rules. ChatService is the heart of the AI flow.
  adapter/
    persistence/jpa/      SQL database through JPA (PostgreSQL, H2, MySQL ...)
    persistence/memory/   Keeps data in maps (used by fast tests)
    messaging/            WhatsApp Cloud API, website chat, offline logger
    ai/                   RuleBasedAgent (offline) and AnthropicAgent (Claude)
    storage/              LocalFileStorage (photos on disk)
  web/          REST controllers, JSON shapes (dto/Dtos.java), error handling
  config/       Settings classes, CORS, API key filter, demo data seeder
src/main/resources
  application.yml            all settings, with comments
  application-postgres.yml   PostgreSQL profile
  db/migration/V1__init.sql  the tables
src/test/java                tests
```

Where to look when you want to...

| ...change | open |
|---|---|
| what the AI says offline | `adapter/ai/RuleBasedAgent.java` |
| how leads become hot, warm or cold | `service/LeadScorer.java` |
| the Claude instructions | `AnthropicAgent.systemPrompt(...)` |
| the follow up wording | `FollowUpService.compose(...)` |
| validation rules for listings | `PropertyService.validate(...)` |
| what a screen receives as JSON | `web/dto/Dtos.java` and `web/Mapper.java` |

---

## 7. API map: frontend file to endpoint

| Frontend file (mock) | Endpoint(s) |
|---|---|
| `data/properties.js`, `PropertiesContext` | `GET/POST /api/properties`, `GET/PUT/DELETE /api/properties/{id}` |
| photo upload in `PropertyFormPage` | `POST /api/uploads` (multipart field `file`) returns `{url}`; put the URL in the property's `image` |
| `lib/copywriter.js` | `POST /api/ai/copywriter` with the property fields (and optional `variant`) |
| `lib/extractListing.js` | `POST /api/ai/extract-listing` with `{text}` returns `{found, count}` |
| `data/inbox.js`, `InboxPage` | `GET /api/conversations?filter=all\|unread\|hot&q=...`, `GET /api/conversations/summary` |
| open a chat | `POST /api/conversations/{id}/read` |
| AI toggle | `PUT /api/conversations/{id}/ai` with `{"active":true}` |
| send a message | `POST /api/conversations/{id}/messages` with `{"text":"..."}` |
| internal note and voice memo | `POST /api/conversations/{id}/notes`, `.../voice-notes` with `{"text":"..."}` |
| `data/visits.js`, `VisitsContext` | `GET /api/visits?from=YYYY-MM-DD&to=YYYY-MM-DD`, `POST`, `PATCH /{id}`, `DELETE /{id}`, `GET /api/visits/time-slots` |
| `data/automation.js`, `AutomationPage` | `GET /api/automation/workflow`, `PUT` (save draft), `POST /api/automation/workflow/publish` |
| `data/mock.js` (user, stats, chart, priority chats, nav counts) | `GET /api/dashboard` |

Errors always look like `{"status":422,"message":"...","errors":{"title":"Enter a property name."}}`, so you can show `errors.title` next to the field. A double booked visit returns `409`.

Two small differences from the mock data:
- `aiEngine.accuracyToday` does not exist, because nothing measures accuracy yet. The API returns `aiEngine: {online, provider}`. Remove that line from `Sidebar.jsx` or show the provider name.
- Conversations have no `typing` indicators (they are always `false`). That needs live push, see Section 13.

---

## 8. Connect your React frontend

**Step 8.1.** Create `src/lib/api.js` in the frontend:

```js
const BASE = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';
const KEY = import.meta.env.VITE_API_KEY; // only if you set CRM_API_KEY on the backend

async function request(path, options = {}) {
  const res = await fetch(`${BASE}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(KEY ? { 'X-API-Key': KEY } : {}),
      ...options.headers,
    },
  });
  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    const error = new Error(data?.message ?? 'Request failed');
    error.fieldErrors = data?.errors ?? {};
    error.status = res.status;
    throw error;
  }
  return data;
}

export const api = {
  properties: {
    list: () => request('/api/properties'),
    create: (body) => request('/api/properties', { method: 'POST', body: JSON.stringify(body) }),
    update: (id, body) => request(`/api/properties/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
    remove: (id) => request(`/api/properties/${id}`, { method: 'DELETE' }),
    uploadImage: async (file) => {
      const form = new FormData();
      form.append('file', file);
      const res = await fetch(`${BASE}/api/uploads`, { method: 'POST', body: form, headers: KEY ? { 'X-API-Key': KEY } : {} });
      return (await res.json()).url;
    },
  },
  conversations: {
    list: (filter = 'all', q = '') => request(`/api/conversations?filter=${filter}&q=${encodeURIComponent(q)}`),
    markRead: (id) => request(`/api/conversations/${id}/read`, { method: 'POST' }),
    setAi: (id, active) => request(`/api/conversations/${id}/ai`, { method: 'PUT', body: JSON.stringify({ active }) }),
    send: (id, text) => request(`/api/conversations/${id}/messages`, { method: 'POST', body: JSON.stringify({ text }) }),
    note: (id, text) => request(`/api/conversations/${id}/notes`, { method: 'POST', body: JSON.stringify({ text }) }),
  },
  visits: {
    list: (from, to) => request(`/api/visits?from=${from}&to=${to}`),
    create: (body) => request('/api/visits', { method: 'POST', body: JSON.stringify(body) }),
    update: (id, body) => request(`/api/visits/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
    remove: (id) => request(`/api/visits/${id}`, { method: 'DELETE' }),
  },
  automation: {
    get: () => request('/api/automation/workflow'),
    saveDraft: (steps, settings) => request('/api/automation/workflow', { method: 'PUT', body: JSON.stringify({ steps, settings }) }),
    publish: () => request('/api/automation/workflow/publish', { method: 'POST' }),
  },
  dashboard: () => request('/api/dashboard'),
};
```

Add `VITE_API_URL=http://localhost:8080` to the frontend `.env`.

**Step 8.2.** Replace mock data one screen at a time. Do the easiest first:

1. `PropertiesContext.jsx`: load with `api.properties.list()` in a `useEffect`, and make `addProperty`, `updateProperty`, `deleteProperty` call the API and then update state with the returned object.
2. `DashboardPage.jsx` and the sidebar: call `api.dashboard()`.
3. `CalendarPage`: load visits for the visible week, and show `error.fieldErrors.time` when you get a `409`.
4. `AutomationPage`: load on start, call `saveDraft` and `publish`. The server returns `dirty`, so you can drop the JSON snapshot comparison.
5. `InboxPage`: load with `api.conversations.list()`. Because buyers write at any time, **refresh every 5 seconds**:

```js
useEffect(() => {
  const load = () => api.conversations.list(filter, query).then(setItems);
  load();
  const timer = setInterval(load, 5000);
  return () => clearInterval(timer);
}, [filter, query]);
```

**Step 8.3.** CORS. The backend allows `http://localhost:5173` by default. When your frontend is deployed (for example on Vercel), set the backend variable `CORS_ORIGINS=https://your-app.vercel.app` (separate several with commas).

---

## 9. Connect real WhatsApp (Meta Cloud API)

Do Sections 3 to 5 first. You need a public HTTPS address for Meta to call, so either deploy (Section 14) or use a tunnel such as `ngrok http 8080` while developing.

**Step 9.1. Create the Meta app**
1. Go to https://developers.facebook.com, create an app of type **Business**, and add the **WhatsApp** product.
2. In **WhatsApp, API Setup**, note the **Phone number ID** and create a **temporary access token** (later replace it with a permanent System User token from Business Settings).
3. Under **App settings, Basic**, copy the **App Secret**.

**Step 9.2. Set environment variables on the backend**

```
WHATSAPP_ENABLED=true
WHATSAPP_PHONE_NUMBER_ID=<phone number id>
WHATSAPP_ACCESS_TOKEN=<token>
WHATSAPP_APP_SECRET=<app secret>
WHATSAPP_VERIFY_TOKEN=<any long random text you invent>
DEV_ENDPOINTS=false
```

**Step 9.3. Register the webhook.** In **WhatsApp, Configuration, Webhook**, set:
- Callback URL: `https://YOUR-PUBLIC-URL/webhooks/whatsapp`
- Verify token: the same text as `WHATSAPP_VERIFY_TOKEN`

Click **Verify and save** (Meta calls `GET /webhooks/whatsapp`), then subscribe to the **messages** field.

**Step 9.4. Test.** Message your WhatsApp test number from your phone. The message appears in `GET /api/conversations` and the AI replies.

What changed in the code? **Nothing.** `WHATSAPP_ENABLED=true` makes Spring create `WhatsAppCloudGateway` instead of `LoggingWhatsAppGateway`. That is the replaceable design working.

> **Important Meta rule (the 24 hour window):** you can send free text only within 24 hours after the buyer's last message. Later messages must use a pre approved **template message**. The follow up automation (Section 12) sends free text, so a follow up on day 2 or day 11 will be rejected by Meta unless you add templates. See "Known limits".

---

## 10. Connect a real AI agent (Claude)

The default `RuleBasedAgent` is a simple offline script so you can test. To use Claude:

1. Create an API key at https://console.anthropic.com.
2. Set:

```
AI_PROVIDER=anthropic
ANTHROPIC_API_KEY=<your key>
COMPANY_NAME=Your Agency Name
```

3. Restart. `AnthropicAgent` now writes replies. It sends the recent conversation plus your current listings (up to 30, newest first) and instructions to the model. If the model says it cannot help or the buyer wants a human, it adds a `[HANDOFF]` marker, which the code removes and uses to switch the AI off for that chat. If the Anthropic API is down, the code falls back to the rules agent so buyers still get an answer.

The model name defaults to `claude-sonnet-5-5` and can be changed with `ANTHROPIC_MODEL`. Check the model list in the Anthropic documentation for current names.

To change the personality, edit `AnthropicAgent.systemPrompt(...)`. Keep the rules about never inventing listings.

---

## 11. Recipes: replace things

### Recipe A. Use a different SQL database (for example MySQL)
1. In `pom.xml`, add the MySQL driver and remove `postgresql` if you want.
2. Create `application-mysql.yml` with `spring.datasource.url`, `username`, `password`.
3. Read `V1__init.sql`: it uses plain types. MySQL may need `DATETIME(6)` instead of `TIMESTAMP WITH TIME ZONE`, and `FALSE/TRUE` for booleans. Change only what the database complains about.
4. Run with `-Dspring-boot.run.profiles=mysql`.

No Java changes: the JPA adapter does not care which SQL database is behind it.

### Recipe B. Use a non SQL database (for example MongoDB)
1. Make a package `adapter/persistence/mongo`.
2. Write four classes implementing `PropertyRepository`, `ConversationRepository`, `VisitRepository` and `WorkflowRepository`. Look at `adapter/persistence/memory/*` as the smallest working example.
3. Mark each with `@ConditionalOnProperty(name = "propsell.persistence", havingValue = "mongo")`.
4. Set `propsell.persistence: mongo`. The services do not change.

### Recipe C. Use another AI model
Create `adapter/ai/MyAgent.java`:

```java
@Component
@ConditionalOnProperty(name = "propsell.ai.provider", havingValue = "myagent")
public class MyAgent implements AiAgent {
    @Override
    public AgentReply reply(AgentRequest request) {
        // request.conversation() = the chat, request.inventory() = listings
        String text = callYourModel(request);
        return new AgentReply(text, false);   // true as the second value hands the chat to a human
    }
}
```

Then set `AI_PROVIDER=myagent`. Read `AnthropicAgent` for a full HTTP example.

### Recipe D. Use another WhatsApp provider (for example Twilio)
Create a class that implements `MessagingGateway` with `channel()` returning `Channel.WHATSAPP`, and a webhook controller that converts that provider's JSON to a `ChatService.InboundMessage` and calls `chat.handleInbound(...)`. Disable the Meta gateway with `WHATSAPP_ENABLED=false` and mark yours with its own property. `ChatService` does not change. Only one gateway per channel may exist (the app stops with a clear error if two do).

### Recipe E. Add a new channel (for example Telegram)
Add `TELEGRAM` to the `Channel` enum, write a gateway for it and an inbound controller. The inbox, AI and automation work immediately.

### Recipe F. Store photos in S3 or Cloudinary
Write a `FileStorage` class that uploads the bytes and returns the public URL. Delete `LocalFileStorage` (or give it a condition). `UploadController` does not change.

---

## 12. Follow up automation

The Automation page edits a **draft**. **Publish** copies it to the live version. A scheduler can then send the next step when a buyer has been quiet for the step's wait days.

Turn it on: `FOLLOWUPS_ENABLED=true`. It checks every minute. Rules, all in `FollowUpService`:
- Only chats where the AI is on (when "Pause on human reply" is on).
- Only when the last message was ours (a waiting buyer is never nagged).
- The wait is counted from the last message in the chat.
- Quiet hours (when switched on) are 8 pm to 8 am Sri Lanka time.
- When the buyer answers, the sequence starts again.

The "optimized timing" switch is saved but does nothing yet. It is a placeholder for you to build.

---

## 13. Real time updates (later)

Right now the frontend polls. When you want instant updates and typing indicators, add Server Sent Events: a controller method returning `SseEmitter`, and have `ChatService` publish a Spring event after saving a message. The ports design means you can add this without touching the database or AI code.

---

## 14. Deploy to Railway

1. Push the project to GitHub.
2. In Railway: **New Project, Deploy from GitHub repo**. It will find the `Dockerfile`.
3. In the same project: **New, Database, PostgreSQL**. Railway gives your service the variables `PGHOST`, `PGPORT`, `PGUSER`, `PGPASSWORD`, `PGDATABASE`. The `postgres` profile (set in the Dockerfile) reads exactly these. If your service cannot see them, add them as variable references to the database service.
4. Add the other variables: `CORS_ORIGINS`, `CRM_API_KEY`, `WHATSAPP_*`, `AI_PROVIDER`, `ANTHROPIC_API_KEY`, `DEV_ENDPOINTS=false`.
5. Under **Settings, Networking**, generate a public domain. Your webhook URL is `https://<domain>/webhooks/whatsapp`.
6. Check `https://<domain>/actuator/health` returns `{"status":"UP"}`.
7. Photos: Railway's disk is erased on every deploy. Either attach a **Volume** mounted at `/app/uploads`, or write the S3 adapter (Recipe F). Set `PUBLIC_BASE_URL=https://<domain>` so photo links are absolute.
8. Memory: Java apps can use more than a small plan expects. If the service restarts, add the variable `JAVA_TOOL_OPTIONS=-Xmx300m`.

---

## 15. Troubleshooting (start here if `mvn verify` fails)

| Symptom | Likely fix |
|---|---|
| `Could not find artifact ...spring-boot-starter-parent:3.5.7` | Change the version in `pom.xml` to the newest 3.5.x. |
| Compile error in a JPA class, or "not an entity" | Check the class has `@Entity` and the field names match the SQL column names in `V1__init.sql`. |
| `Schema ... missing table` or SQL error at start | Flyway could not run `V1__init.sql`. Read the error line. For H2 or PostgreSQL, a type name is usually the problem. |
| `Unable to find column ...` / `column ... does not exist` | A name in an entity `@Column(name=...)` does not match the SQL file. Make them identical. |
| `Failed to bind properties under 'propsell...'` | A typo in `application.yml`. Names must match the record fields in `config/*Properties.java`. |
| `Two MessagingGateway beans for channel WHATSAPP` | You enabled two WhatsApp gateways. Only one may be active. |
| `No qualifying bean of type AiAgent` | `propsell.ai.provider` has a value no agent matches. Use `rules` or `anthropic`. |
| Tests pass but the frontend shows CORS errors | Add the frontend address to `CORS_ORIGINS`. |
| WhatsApp webhook verification fails | `WHATSAPP_VERIFY_TOKEN` must equal what you typed in Meta, and the app must be reachable over HTTPS. |
| Webhook returns 401 | `WHATSAPP_APP_SECRET` is wrong. Copy it again from Meta, App settings, Basic. |
| `401` on every `/api` call | `CRM_API_KEY` is set but the frontend does not send `X-API-Key`. |

Useful commands: `mvn -q test`, `mvn spring-boot:run`, and add `--debug` to see why Spring chose a bean.

---

## 16. Known limits and what to build next

Be honest about these before real customers use it:

1. **No login.** The CRM API is open, or protected by one shared key (`CRM_API_KEY`) which is only a temporary lock. A key in browser code can be read. Add Spring Security with JWT logins and agent accounts next. This is the most important item.
2. **WhatsApp 24 hour rule and templates.** See Section 9. To follow up later you must add a template sending method to the gateway and register templates in Meta.
3. **Public chat endpoints have no rate limit.** Add one (for example Bucket4j) before putting the widget on a live site. Also tighten `@CrossOrigin` in `PublicChatController` to the client's domain.
4. **AI mistakes.** The model can still be wrong about price or availability. Keep the human takeover visible, and review early conversations.
5. **Personal data.** You store names, phone numbers and chats. Check privacy rules that apply to your client (Sri Lanka's Personal Data Protection Act), tell buyers an AI is replying, and handle deletion requests.
6. **Photos** on local disk need a Railway Volume or S3.
7. **Performance.** The inbox loads all conversations. That is fine for hundreds of chats. For thousands, add paging to `ConversationRepository`.
8. **Lead scoring** is simple keyword rules. It is meant to be replaced or improved.
9. **Messages that are not text** (images, voice notes) are stored as placeholders like `[image message received]`.
10. **Single workflow, single team.** There is one follow up workflow and no multi agency separation yet.
11. **Spring Boot 3.5** is an older line. Plan an upgrade to the current major version after everything works.
