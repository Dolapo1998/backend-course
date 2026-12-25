\# Task and Label Manager



A Kotlin and Ktor REST API for creating tasks, tracking completion, and organizing tasks with reusable labels. The project builds on the course labs for PostgreSQL, JWT authentication, Docker, and caching.



\## Run locally



Start Docker Desktop and run these commands from the `backend-course` repository root in PowerShell. The example passwords are for local testing.



```powershell

$env:DATABASE\_PASSWORD = 'lab-local-database-password'

$env:ADMIN\_PASSWORD = 'lab-local-admin-password'

$env:ALICE\_PASSWORD = 'lab-local-alice-password'

$env:JWT\_SECRET = \[guid]::NewGuid().ToString('N') + \[guid]::NewGuid().ToString('N')

docker compose -f ".\\final-project\\docker-compose.yml" up --build -d

```



Once the app starts, run `curl.exe -i http://127.0.0.1:18082/health`. A healthy app returns `200 OK` and `{"status":"UP","database":"UP"}`.



\## API endpoints



Send the token returned by login as `Authorization: Bearer <token>` on protected requests. The `admin` account can delete tasks.



| Method | Path | Purpose |

| --- | --- | --- |

| GET | `/health` | Check the API and PostgreSQL |

| POST | `/api/auth/login` | Sign in and receive a JWT |

| GET | `/api/tasks` | List tasks |

| POST | `/api/tasks` | Create a task |

| GET | `/api/tasks/{id}` | Get a task by ID |

| PUT | `/api/tasks/{id}` | Update a task |

| PATCH | `/api/tasks/{id}/toggle` | Toggle task completion |

| DELETE | `/api/tasks/{id}` | Delete a task as an administrator |

| GET | `/api/tasks/completed`, `/api/tasks/pending`, `/api/tasks/high-priority` | Filter tasks |

| GET | `/api/labels` | List labels |

| PUT | `/api/labels/{name}` | Create or retrieve a label by name |

| GET | `/api/tasks/{id}/labels` | List a task’s labels |

| PUT | `/api/tasks/{id}/labels/{labelId}` | Attach a label to a task |

| GET | `/metrics/cache` | Read cache hit and miss counts |

| GET | `/metrics` | Read Prometheus metrics |



\## Verify the label workflow



```powershell

$base = 'http://127.0.0.1:18082'

$login = Invoke-RestMethod -Method Post -Uri "$base/api/auth/login" -ContentType 'application/json' -Body '{"username":"alice","password":"lab-local-alice-password"}'

$headers = @{ Authorization = "Bearer $($login.token)" }

$task = Invoke-RestMethod -Method Post -Uri "$base/api/tasks" -Headers $headers -ContentType 'application/json' -Body '{"title":"Review final project","priority":5}'

$label = Invoke-RestMethod -Method Put -Uri "$base/api/labels/coursework" -Headers $headers

curl.exe -i -X PUT -H "Authorization: Bearer $($login.token)" "$base/api/tasks/$($task.id)/labels/$($label.id)"

Invoke-RestMethod -Uri "$base/api/tasks/$($task.id)/labels" -Headers $headers

```



Attaching the label returns `204 No Content`. The final request lists `coursework` on the task.



\## Database and application design



PostgreSQL stores `users`, `tasks`, `labels`, and `task\_labels`. The `task\_labels` table links tasks and labels, and its combined primary key prevents duplicate links.



Repository classes handle database access. Services validate task and label data. Caffeine caches task-by-ID reads and updates or removes entries when tasks change. Ktor logs requests with their HTTP statuses and returns JSON error responses.



\## Tests and GitHub Actions



Run the tests from the repository root with JDK 21:



```powershell

.\\gradlew.bat -p .\\final-project test --console=plain

```



The suite runs 21 tests, including 10 unit tests and 11 HTTP integration tests. The final project tests cover login, administrator access, cache behavior, health checks, and attaching labels.



GitHub Actions runs the tests, builds the Docker image, and makes the test report and runnable JAR available as workflow artifacts.

