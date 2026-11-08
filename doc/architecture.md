```mermaid
flowchart LR
    Client["Client JavaFX<br/>(enseignant / étudiant)"]
    GW["Gateway<br/>routage + contrôle du rôle"]

    US["User service"]
    QS["Question service"]
    ES["Exam service"]
    GS["Grading service"]

    PG1[("PostgreSQL<br/>utilisateurs")]
    PG2[("PostgreSQL<br/>questions")]
    MY[("MySQL<br/>examens, sessions,<br/>réponses autosauvegardées")]
    PG3[("PostgreSQL<br/>résultats")]

    MQ{{"RabbitMQ<br/>file exam-submitted"}}

    Client -->|HTTP| GW
    GW --> US
    GW --> QS
    GW --> ES
    GW --> GS

    US --> PG1
    QS --> PG2
    ES --> MY
    GS --> PG3

    ES -.->|publie l'événement<br/>examen soumis| MQ
    MQ -.->|consomme| GS
```
