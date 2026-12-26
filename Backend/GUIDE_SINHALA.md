# PropSell AI: IntelliJ IDEA සමඟ Backend සහ Frontend සම්බන්ධ කරගැනීමේ පියවරෙන් පියවර මාර්ගෝපදේශය

මෙම මාර්ගෝපදේශය ආරම්භක (beginner) අයෙකු සඳහා ලියා ඇත. පියවර අනුපිළිවෙලින්ම කරන්න. එක් පියවරක් සාර්ථක බව තහවුරු කරගෙන ඊළඟ පියවරට යන්න.

> **වැදගත් අවවාදය:** Backend කේතයේ Spring කොටස් (controllers, database, tests) මා සතුව Maven සමඟ compile කර පරීක්ෂා කිරීමට නොහැකි විය. එබැවින් ඔබේ පළමු `mvn verify` එකේදී කුඩා errors කිහිපයක් පෙනෙන්නට පුළුවන්. එය සාමාන්‍යයි. 5 වන පියවරේ කොටසේ විසඳුම් ඇත.

---

## 1 වන පියවර: අවශ්‍ය මෘදුකාංග install කරගන්න (එක් වරක් පමණි)

| මෘදුකාංගය | අවශ්‍ය version | බාගත කරන තැන |
|---|---|---|
| Java JDK | 17 හෝ ඊට වැඩි (ඔබ සතු 17 ප්‍රමාණවත්) | https://adoptium.net (Temurin 17 හෝ 21) |
| IntelliJ IDEA | Community (නොමිලේ) | https://www.jetbrains.com/idea/download |
| Node.js | LTS (20 හෝ 22) | https://nodejs.org |
| Docker Desktop | PostgreSQL සඳහා පමණි (7 වන පියවර) | https://www.docker.com/products/docker-desktop |

Install කළ පසු **Terminal (Windows නම් PowerShell)** එකක් විවෘත කර මෙය ටයිප් කර බලන්න:

```
java -version
node -v
npm -v
```

`java -version` එකෙන් `17` හෝ ඊට වැඩි අගයක් පෙන්විය යුතුයි. නොපෙන්වන්නේ නම් පරිගණකය restart කර නැවත බලන්න.

> Maven වෙනම install කිරීම අවශ්‍ය නැත. IntelliJ සතුව Maven ඇතුළත් වේ.

---

## 2 වන පියවර: ගොනු සකස් කරගන්න

1. ඔබට ලැබුණු `PropSell-Backend.zip` ගොනුව **Extract** කරන්න. `propsell-backend` නමින් folder එකක් ලැබේ.
2. ඔබේ frontend `Property.zip` ගොනුවද **Extract** කරන්න. `Property` folder එකක් ලැබේ.
3. දෙකම එකම තැනක තබන්න. උදාහරණයක්:

```
C:\Projects\PropSell\
   propsell-backend\     (Backend: Spring Boot)
   Property\             (Frontend: React)
```

> Folder නාමවල හෝ path එකේ සිංහල අකුරු සහ හිස්තැන් නොතිබීම වඩාත් හොඳයි.

---

## 3 වන පියවර: Backend එක IntelliJ IDEA හි විවෘත කරන්න

1. IntelliJ IDEA විවෘත කර **Open** ක්ලික් කරන්න.
2. `propsell-backend` folder එක තෝරා **OK** ක්ලික් කරන්න. (`pom.xml` ගොනුව තෝරාගෙන **Open as Project** කළත් හරි.)
3. "Trust Project?" ප්‍රශ්නයට **Trust Project** ක්ලික් කරන්න.
4. දකුණු පස පහළ කෙළවරේ "Maven projects need to be imported" ලෙස පණිවිඩයක් ආවොත් **Load / Import** ක්ලික් කරන්න. IntelliJ libraries බාගත කිරීමට ටික වේලාවක් (මිනිත්තු 2 සිට 10 දක්වා) ගත වේ. පහළ තීරුවේ progress bar එක අවසන් වන තුරු රැඳී සිටින්න.

### Java SDK සකසන්න (17)

1. **File → Project Structure → Project** වෙත යන්න.
2. **SDK** ලෙස `17` (හෝ 21) තෝරන්න. ලැයිස්තුවේ නොමැති නම් **Add SDK → Download JDK** ක්ලික් කර Version `17`, Vendor `Eclipse Temurin` තෝරා Download කරන්න.
3. **Language level** එක `17` බවට පත් කරන්න. **OK** ක්ලික් කරන්න.

### Lombok හෝ plugin අවශ්‍යද?

නැත. මෙම project එකට අමතර plugin අවශ්‍ය නැත.

---

## 4 වන පියවර: පළමු වරට Backend එක ධාවනය කරන්න

1. වම් පස project tree එකේ මෙම ගොනුව විවෘත කරන්න:
   `src/main/java/com/propsell/PropsellApplication.java`
2. ගොනුව තුළ `public static void main` අසල ඇති **කොළ පාට ▶ (Run)** බොත්තම ක්ලික් කර **Run 'PropsellApplication'** තෝරන්න.
3. පහළ **Run** කවුළුවේ අවසානයේ මෙවැනි පේළියක් පෙනිය යුතුයි:

```
Started PropsellApplication in 5.2 seconds
```

4. Browser එකක මෙම ලිපින විවෘත කර බලන්න:
   - http://localhost:8080/actuator/health → `{"status":"UP"}` පෙන්විය යුතුයි
   - http://localhost:8080/api/properties → ගෘහ දේපළ 8ක JSON ලැයිස්තුවක් පෙන්විය යුතුයි

මේ මොහොතේ Backend එක **H2 නම් තාවකාලික database** එකක් භාවිතා කරයි (සැකසුම් අවශ්‍ය නැත). Backend එක නවත්වූ විට data මැකී යයි. PostgreSQL 7 වන පියවරේදී සම්බන්ධ කරමු.

Backend එක නවත්වීමට Run කවුළුවේ රතු **■ (Stop)** බොත්තම ඔබන්න.

---

## 5 වන පියවර: Tests ධාවනය කර errors තිබේ නම් නිවැරදි කරන්න

### IntelliJ හරහා
1. දකුණු පස **Maven** tab එක විවෘත කරන්න. (නොපෙනේ නම් **View → Tool Windows → Maven**.)
2. **propsell-backend → Lifecycle → verify** මත double click කරන්න.
3. අවසානයේ `BUILD SUCCESS` පෙනිය යුතුයි.

### Terminal හරහා (විකල්පය)
IntelliJ පහළ **Terminal** tab එකේ:

```
mvn verify
```

(Terminal එකේ `mvn` හඳුනාගත නොහැකි නම් Maven tab එකේ ක්‍රමය භාවිතා කරන්න.)

### Errors ආවොත් කළ යුතු දේ

| පෙනෙන දෝෂය | විසඳුම |
|---|---|
| `Could not find artifact ...spring-boot-starter-parent:3.5.7` | `pom.xml` හි `<parent>` යටතේ ඇති `<version>3.5.7</version>` අගය, https://start.spring.io හි පෙන්වන නවතම `3.5.x` එකට වෙනස් කර, Maven tab එකේ **Reload** (රවුම් ඊතල) ක්ලික් කරන්න. |
| `release version 17 not supported` | 3 වන පියවරේ Java SDK සැකසීම නැවත කරන්න (SDK එක 17 හෝ ඊට වැඩි විය යුතුයි). |
| `column ... does not exist` හෝ `Table ... not found` | Entity එකේ column නාමය `V1__init.sql` හි නාමයට සමාන නොවීමකි. දෝෂ පණිවිඩයේ ඇති නම බලා නිවැරදි කරන්න. |
| Red පාට compile error එකක් | දෝෂ පණිවිඩය සම්පූර්ණයෙන් copy කර මට එවන්න. මම නිවැරදි කර දෙන්නම්. |

**ඔබට තනිවම විසඳාගත නොහැකි errors ආවොත්, Maven output එකේ පළමු `ERROR` පේළි කිහිපය මට එවන්න.** එය වේගවත්ම ක්‍රමයයි.

Tests pass වන තුරු 6 වන පියවරට නොයන්න. (කඩිනමින් යාමට අවශ්‍ය නම් tests අතහැර 4 වන පියවරේ ආකාරයට run කළ හැක. නමුත් tests මඟින් දෝෂ ඉක්මනින් හඳුනාගත හැක.)

---

## 6 වන පියවර: Frontend එක Backend එක සමඟ සම්බන්ධ කරන්න

Backend එක ධාවනය වන තත්ත්වයේ (4 වන පියවර) තබාගෙන මෙය කරන්න.

### 6.1 Frontend එක IntelliJ හි විවෘත කරන්න
1. **File → Open** → `Property` folder එක තෝරන්න. **New Window** ලෙස විවෘත කරන්න.
2. පහළ **Terminal** tab එකේ (එම `Property` folder තුළ) ටයිප් කරන්න:

```
npm install
```

මිනිත්තු කිහිපයක් ගත වේ. අවසානයේ `node_modules` folder එක සෑදේ.

### 6.2 සම්බන්ධතා ගොනු එකතු කරන්න
Backend zip එක තුළ `frontend-files` නම් folder එකක් ඇත. එහි ගොනු 3ක් තිබේ:

| Backend zip එකේ ගොනුව | Frontend project එකේ තැබිය යුතු තැන |
|---|---|
| `frontend-files/api.js` | `Property/src/lib/api.js` (අලුත් ගොනුවක්) |
| `frontend-files/PropertiesContext.jsx` | `Property/src/context/PropertiesContext.jsx` (පවතින ගොනුව **මත ප්‍රතිස්ථාපනය** කරන්න) |
| `frontend-files/env.example` | `Property/.env` ලෙස copy කර නම වෙනස් කරන්න |

`.env` ගොනුවේ අන්තර්ගතය:

```
VITE_API_URL=http://localhost:8080
```

### 6.3 Property form ගොනුව වෙනස් කරන්න (ඉතා වැදගත්)
දැන් `addProperty` සහ `updateProperty` යන්නේ server එකට නිසා ඒවා **async** බවට පත්විය. එබැවින් `src/pages/PropertyFormPage.jsx` හි `onSubmit` function එක මෙසේ වෙනස් කරන්න.

**පැරණි කේතය** (පේළි 144 ආසන්නයේ):

```jsx
  const onSubmit = (e) => {
    e.preventDefault();
    const found = validate(values);
    setErrors(found);
    if (Object.keys(found).length > 0) {
      requestAnimationFrame(() => formRef.current?.querySelector('[aria-invalid="true"]')?.focus());
      return;
    }

    const data = toProperty(values);
    savedRef.current = true;
    if (isEdit) {
      updateProperty(id, data);
      navigate('/inventory', { state: { flash: `“${data.title}” was updated.`, highlightId: id } });
    } else {
      const created = addProperty(data);
      navigate('/inventory', {
        state: { flash: `“${created.title}” was added to your inventory.`, highlightId: created.id },
      });
    }
  };
```

**අලුත් කේතය** (මෙයින් ප්‍රතිස්ථාපනය කරන්න):

```jsx
  const onSubmit = async (e) => {
    e.preventDefault();
    const found = validate(values);
    setErrors(found);
    if (Object.keys(found).length > 0) {
      requestAnimationFrame(() => formRef.current?.querySelector('[aria-invalid="true"]')?.focus());
      return;
    }

    const data = toProperty(values);
    savedRef.current = true;
    try {
      if (isEdit) {
        await updateProperty(id, data);
        navigate('/inventory', { state: { flash: `“${data.title}” was updated.`, highlightId: id } });
      } else {
        const created = await addProperty(data);
        navigate('/inventory', {
          state: { flash: `“${created.title}” was added to your inventory.`, highlightId: created.id },
        });
      }
    } catch (err) {
      savedRef.current = false;
      setErrors(err.fieldErrors ?? {});
      window.alert(err.message || 'Could not save the property. Is the backend running?');
    }
  };
```

වෙනස්කම්: `async`, `await`, `try/catch` එකතු වීම පමණි. Server එකෙන් validation errors ආවොත් ඒවා අදාළ field එක අසල පෙන්වයි.

### 6.4 Frontend එක ධාවනය කරන්න
Frontend terminal එකේ:

```
npm run dev
```

පෙන්වන ලිපිනය (සාමාන්‍යයෙන් **http://localhost:5173**) browser එකේ විවෘත කරන්න.

### 6.5 සම්බන්ධතාව පරීක්ෂා කරන්න (checklist)

| # | කළ යුතු දේ | අපේක්ෂිත ප්‍රතිඵලය |
|---|---|---|
| 1 | **Inventory** පිටුව විවෘත කරන්න | Backend හි demo දේපළ 8 පෙනේ (Lakeview Residences, Horizon Plot ආදිය) |
| 2 | **Add property** මගින් අලුත් දේපළක් එක් කරන්න | Inventory හි ඉහළින් පෙනේ |
| 3 | Browser හි http://localhost:8080/api/properties විවෘත කරන්න | ඔබ එක් කළ දේපළ JSON හි ඇත |
| 4 | දේපළක් edit කර save කරන්න, page refresh කරන්න | වෙනස්කම් තවමත් ඇත (server එකේ save වී ඇත) |
| 5 | දේපළක් delete කරන්න | අතුරුදහන් වේ |
| 6 | Photo එකක් සහිතව දේපළක් එක් කරන්න | Refresh කළත් photo එක පෙනේ |
| 7 | Backend එක නවත්වා (■) page එක refresh කරන්න | දේපළ ලැයිස්තුව හිස් වේ, console හි error ඇත. (Backend නැති නිසා සාමාන්‍යයි) |

**Photo (6) පෙනෙන්නේ නැතිනම්:** IntelliJ හි Backend **Run Configuration** එකට Environment variable එකක් එක් කරන්න: `PUBLIC_BASE_URL=http://localhost:8080` (7.2 හි ආකාරයට Edit Configurations හරහා; 7.2 නොකළත් මෙම variable එක පමණක් එකතු කළ හැක). එවිට photo ලිපිනය සම්පූර්ණ URL එකක් ලෙස ලැබේ.

### 6.6 CORS දෝෂය (Browser console හි රතු පාට පණිවිඩය)
`blocked by CORS policy` ලෙස දෝෂයක් ආවොත්: Frontend එක `5173` හැර වෙනත් port එකකින් (උදා: `5174`) ධාවනය වන්නට පුළුවන. එවිට Backend Run Configuration හි Environment variable එකක් එක් කරන්න:

```
CORS_ORIGINS=http://localhost:5173,http://localhost:5174
```

### 6.7 ඉතිරි පිටු සම්බන්ධ කිරීම
Inventory වැඩ කළ පසු ඉතිරි පිටු එකින් එක මෙසේ සම්බන්ධ කරන්න. `GUIDE.md` හි 7 සහ 8 කොටස්වල සවිස්තර ඇත.

1. **Dashboard** → `api.dashboard()` භාවිතයෙන් stats, chart, priority chats ගන්න
2. **Calendar** → `api.visits.list(from, to)`; 409 error ආවොත් "මෙම වේලාව දැනටමත් වෙන් කර ඇත" පෙන්වන්න
3. **Automation** → `api.automation.get()`, `saveDraft`, `publish`
4. **Inbox** → `api.conversations.list()` සහ ඉන්පසු **සෑම තත්පර 5කට වරක් refresh කරන්න** (ගැනුම්කරුවන් ඕනෑම වේලාවක පණිවිඩ එවන බැවින්)

---

## 7 වන පියවර: PostgreSQL database එකට මාරු වන්න

මෙය කේතයේ වෙනසක් නොකර configuration පමණක් වෙනස් කිරීමකි.

### 7.1 PostgreSQL ආරම්භ කරන්න (Docker සමඟ)
1. Docker Desktop විවෘත කර එය ධාවනය වන තුරු (icon එක කොළ වන තුරු) රැඳී සිටින්න.
2. IntelliJ (Backend window) පහළ **Terminal** එකේ:

```
docker compose up -d
```

3. පරීක්ෂා කිරීමට:

```
docker compose ps
```

`db` සේවාව `running` ලෙස පෙන්විය යුතුයි.

> Docker නොමැතිනම් PostgreSQL සෘජුවම install කර `propsell` නමින් database එකක් සහ `propsell` නමින් user (මුරපදය `propsell`) සාදන්න.

### 7.2 Run Configuration එක වෙනස් කරන්න
1. IntelliJ ඉහළ දකුණු පස **PropsellApplication ▾** ඉන් **Edit Configurations...** ක්ලික් කරන්න.
2. **PropsellApplication** තෝරන්න.
3. **Modify options → Add VM options / Environment variables / Active profiles** යන්න (පෙනෙන ඒවා enable කරන්න).
4. පහත අගයන් දමන්න:
   - **Active profiles:** `postgres`
   - **Environment variables:** `SEED_DEMO_DATA=true;PUBLIC_BASE_URL=http://localhost:8080`
5. **OK** ක්ලික් කර නැවත ▶ ධාවනය කරන්න.

Backend එක ආරම්භ වන විට Flyway ස්වයංක්‍රීයව `V1__init.sql` භාවිතයෙන් PostgreSQL හි tables සාදයි.

### 7.3 Tables සෑදී ඇති බව පරීක්ෂා කරන්න
```
docker compose exec db psql -U propsell -d propsell -c "\dt"
```

`properties`, `conversations`, `messages`, `visits` ආදී tables පෙන්විය යුතුයි.

### 7.4 දත්ත ස්ථිරව ඇති බව පරීක්ෂා කරන්න
Frontend හි දේපළක් එක් කරන්න. Backend එක නවත්වා නැවත ආරම්භ කරන්න. Page එක refresh කළ විට දේපළ තවමත් ඇත්නම් PostgreSQL සාර්ථකව වැඩ කරයි.

> `SEED_DEMO_DATA=true` යනු **හිස් database** එකකට පමණක් demo data දමයි. සත්‍ය භාවිතයේදී මෙය ඉවත් කරන්න.

### 7.5 IntelliJ හි Database බලන්නේ කෙසේද (විකල්ප)
IntelliJ **Community** හි Database tool නැත. **Ultimate** තිබේ නම් දකුණු පස **Database → + → PostgreSQL** (host `localhost`, port `5432`, user/password `propsell`, database `propsell`). Community සඳහා නොමිලේ **DBeaver** භාවිතා කළ හැක.

---

## 8 වන පියවර: WhatsApp ගැනුම්කරුවෙකු ලෙස පරීක්ෂා කරන්න (Meta නොමැතිව)

Backend ධාවනය වන විට, IntelliJ Terminal හි (Windows PowerShell නම් `curl.exe` භාවිතා කරන්න):

```
curl -X POST http://localhost:8080/api/dev/whatsapp/simulate -H "Content-Type: application/json" -d "{\"from\":\"94771234567\",\"name\":\"Test Buyer\",\"text\":\"Is the Kottawa land still available? My budget is around 15 million.\"}"
```

AI පිළිතුර ආපසු ලැබේ. දැන් Frontend හි **Inbox** (6.7 හි සම්බන්ධ කළ පසු) හෝ මෙය බලන්න:

```
curl "http://localhost:8080/api/conversations?q=Test"
```

ගැනුම්කරුගේ පණිවිඩය, AI පිළිතුර, Budget profile සහ matched listing පෙනේ.

සත්‍ය WhatsApp (Meta) සම්බන්ධ කිරීම `GUIDE.md` හි 9 වන කොටසේ ඇත. එයට public HTTPS ලිපිනයක් (Railway හෝ ngrok) අවශ්‍යයි.

---

## 9 වන පියවර: සම්පූර්ණ පද්ධතිය නිවැරදිව වැඩ කරන බව තහවුරු කිරීමේ අවසන් checklist

- [ ] `mvn verify` හි `BUILD SUCCESS`
- [ ] Backend ▶ ධාවනය වේ, `/actuator/health` = `UP`
- [ ] Frontend `npm run dev` ධාවනය වේ
- [ ] Inventory හි දේපළ backend එකෙන් පෙනේ
- [ ] දේපළක් add / edit / delete කළ හැක, refresh කළත් පවතී
- [ ] PostgreSQL profile එකෙන් ධාවනය කළ විට Backend restart කළත් දත්ත පවතී
- [ ] Simulate curl එකෙන් AI පිළිතුරක් ලැබේ

---

## 10 වන පියවර: සුලභ ගැටලු සහ විසඳුම්

| ගැටලුව | හේතුව / විසඳුම |
|---|---|
| `Port 8080 was already in use` | වෙනත් program එකක් 8080 භාවිතා කරයි. Backend පරණ run එක නවත්වන්න (■), නැතහොත් Environment variable `PORT=8081` දමා, Frontend `.env` හි `VITE_API_URL=http://localhost:8081` කරන්න. |
| Frontend හි ලැයිස්තුව හිස් | Backend ධාවනය වේද? `.env` ගොනුව සෑදූ පසු `npm run dev` නැවත ආරම්භ කළාද? (`.env` වෙනස් කළ විට restart අවශ්‍යයි) |
| `Connection refused` PostgreSQL | Docker Desktop ධාවනය වේද? `docker compose ps` බලන්න. Run Configuration හි Active profile `postgres` ද? |
| `password authentication failed` | `docker-compose.yml` හි user/password `propsell` වේ. වෙනත් අගයන් දමා ඇත්නම් `PGUSER`, `PGPASSWORD` variables ගැලපෙන්න. |
| දත්ත base එකේ පරණ දෝෂ සහිත tables | Docker volume මකා නැවත ආරම්භ කරන්න: `docker compose down -v` ඉන්පසු `docker compose up -d` (**සියලු දත්ත මැකේ**). |
| `401` හෝ `Missing or wrong X-API-Key` | `CRM_API_KEY` සකසා ඇත. එය ඉවත් කරන්න, නැතහොත් Frontend `.env` හි `VITE_API_KEY` එක ගැලපෙන ලෙස දමන්න. |
| Edit page එක ක්ෂණිකව "Property not found" පෙන්වයි | දත්ත පූරණය වීමට පෙර පෙනෙන සුළු දෙයකි. Refresh කරන්න. (පසුව `loading` අගය භාවිතා කර ස්ථිර විසඳුමක් දිය හැක.) |
| IntelliJ හි කේතය රතු පාටින් පෙනේ | Maven tab එකේ **Reload All Maven Projects** ක්ලික් කරන්න. |
| වෙනස්කම් පෙනෙන්නේ නැත | Backend වෙනස් කළ විට Stop කර නැවත ▶ ධාවනය කරන්න. |

---

## ඊළඟට කළ යුතු දේ (ප්‍රමුඛතා අනුව)

1. ඉතිරි පිටු (Dashboard, Calendar, Automation, Inbox) සම්බන්ධ කරන්න
2. ඇත්ත AI සම්බන්ධ කරන්න (`GUIDE.md` 10 වන කොටස)
3. Meta WhatsApp සම්බන්ධ කරන්න (`GUIDE.md` 9 වන කොටස)
4. **පිවිසුම් (login) පද්ධතියක් එක් කරන්න.** දැනට API එක විවෘතයි. සත්‍ය ගනුදෙනුකරුවන් භාවිතා කිරීමට පෙර මෙය අත්‍යවශ්‍යයි
5. Railway වෙත deploy කරන්න (`GUIDE.md` 14 වන කොටස)

ඕනෑම පියවරකදී අසීරුතාවයක් ආවොත්, දෝෂ පණිවිඩය (error message) සම්පූර්ණයෙන් මට එවන්න.
