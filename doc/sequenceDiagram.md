```mermaid
sequenceDiagram
    autonumber
    actor E as Étudiant
    participant C as Client JavaFX
    participant G as Gateway
    participant X as Exam service
    participant DB as MySQL
    participant Q as RabbitMQ
    participant R as Grading service
    participant QS as Question service
    participant RDB as PostgreSQL résultats

    Note over E,RDB: 1. Démarrage de l'examen
    E->>C: clique sur Commencer
    C->>G: POST /exams/{id}/sessions + jeton
    G->>G: vérifie le jeton et le rôle étudiant
    G->>X: transmet la requête
    X->>DB: crée la session (startedAt, deadline)
    X-->>C: sessionId + deadline

    Note over E,RDB: 2. Autosave pendant l'examen
    loop toutes les 10 secondes
        C->>G: PUT /sessions/{id}/answers + jeton
        G->>X: transmet
        alt heure serveur avant la deadline
            X->>DB: enregistre les réponses
            X-->>C: 200 OK
        else heure serveur après la deadline
            X-->>C: 409 examen terminé
        end
    end

    Note over E,RDB: 3. Soumission (clic ou timeout)
    C->>G: POST /sessions/{id}/submit + jeton
    G->>X: transmet
    X->>DB: statut SUBMITTED
    X->>Q: publie ExamSubmitted (sessionId, réponses)
    X-->>C: 202 correction en cours

    Note over E,RDB: 4. Correction asynchrone
    Q-->>R: livre ExamSubmitted
    R->>QS: demande les bonnes réponses
    QS-->>R: bonnes réponses
    R->>R: calcule le score (tolérance, crédit partiel)
    R->>RDB: enregistre le résultat

    Note over E,RDB: 5. Consultation du résultat
    E->>C: ouvre Mes résultats
    C->>G: GET /results/me + jeton
    G->>R: transmet
    R->>RDB: lit le résultat
    R-->>C: score ou correction en cours
```
