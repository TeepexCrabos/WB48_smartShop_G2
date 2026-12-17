# Image du back-end Spring Boot, construite en deux étapes.

# --- Étape 1 : compiler le projet avec Maven et Java 25 ---
FROM maven:3.9-eclipse-temurin-25 AS construction
WORKDIR /app
# On copie d'abord le pom.xml seul : Docker garde les dépendances en cache
# tant que le pom.xml ne change pas (les reconstructions sont bien plus rapides)
COPY backend/pom.xml .
RUN mvn -B -q dependency:go-offline
# Les règles de compatibilité lues par le RAG (lot 3) : le pom.xml les prend dans ../donnees,
# c'est-à-dire /donnees vu depuis /app
COPY donnees/regles-compatibilite.md /donnees/
# Puis le code source, et on fabrique le .jar (sans lancer les tests)
COPY backend/src ./src
RUN mvn -B -q package -DskipTests

# --- Étape 2 : l'image finale, avec seulement Java (JRE) et le .jar ---
# Plus légère : ni Maven ni le code source dedans
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=construction /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
