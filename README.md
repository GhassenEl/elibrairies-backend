# E-Librairies Backend (Spring Boot + IA)

Backend Spring Boot pour une **e-librairie** : catalogue, membres, emprunts, avis — avec un module **IA avancé**.

## Stack

- Java 21 · Spring Boot 3.4
- Spring Web · Data JPA · Validation · Actuator
- H2 (dev) · PostgreSQL (prod optionnel)
- IA locale hybride (défaut) + option OpenAI-compatible

## Démarrer

```bash
cd elibrairies-backend
mvn spring-boot:run
```

API : http://localhost:8090  
H2 console : http://localhost:8090/h2-console  
Health : http://localhost:8090/api/v1/health

## Endpoints métier

| Méthode | Chemin | Description |
|---------|--------|-------------|
| GET | `/api/v1/books` | Catalogue |
| POST | `/api/v1/books` | Créer un livre |
| GET/POST | `/api/v1/members` | Membres |
| GET/POST | `/api/v1/loans` | Emprunts |
| POST | `/api/v1/loans/{id}/return` | Retour |
| POST | `/api/v1/reviews` | Avis |

## Endpoints IA avancés

| Méthode | Chemin | Description |
|---------|--------|-------------|
| GET | `/api/v1/ai/recommendations/{memberId}` | Recommandations personnalisées |
| GET | `/api/v1/ai/search?q=...` | Recherche sémantique / smart search |
| GET | `/api/v1/ai/books/{id}/summary` | Résumé IA + thèmes + temps de lecture |
| POST | `/api/v1/ai/chat` | Assistant conversationnel bibliothèque |
| POST | `/api/v1/ai/books/{id}/auto-tag` | Auto-tagging + suggestion de catégorie |
| GET | `/api/v1/ai/overdue-risks` | Score de risque de retard |
| GET | `/api/v1/ai/reading-path/{memberId}` | Parcours de lecture personnalisé |

### Exemple chat

```bash
curl -X POST http://localhost:8090/api/v1/ai/chat \
  -H "Content-Type: application/json" \
  -d "{\"message\":\"Recommande-moi un livre\",\"memberId\":1}"
```

### Exemple recherche IA

```bash
curl "http://localhost:8090/api/v1/ai/search?q=intelligence%20artificielle"
```

## Configuration IA

Dans `application.yml` :

```yaml
elib:
  ai:
    provider: local   # ou openai
    openai:
      api-key: ${OPENAI_API_KEY:}
      model: gpt-4o-mini
```

- `local` : moteur embarqué (similarité, scoring hybride, heuristiques) — **aucune clé requise**
- `openai` : résumés / chat via API compatible OpenAI, avec fallback local

## Données de démo

Au démarrage : 8 livres, 3 membres, 2 emprunts actifs (dont un proche / en retard pour tester le risque IA).

## Repo

https://github.com/GhassenEl/elibrairies-backend
