# King of the Road

King of the Road is an online multiplayer racing game that you play in your browser. It is being developed by four college students for their Computer Science III course, as a way to get real software development experience working on a team.

You can play it at https://kingoftheroad.lol

## About the Game

King of the Road is a top-down racing game for 2 to 4 players. One player creates a lobby and gets a six-digit code, and their friends join using that code. Once everyone is in, the lobby leader starts the race, and after a 10-second countdown all players race on the same track.

A new track is randomly generated for every race, so no two races are the same. The road is covered with obstacles like cones, crates, drums, tires, barricades and oil spills. Each car starts with three gas tanks, and hitting an obstacle costs you a tank. If you lose all three, your car explodes and you are out of the race.

The first player to make it all the way around the track wins. When every player has either finished or been knocked out, the results are shown to everyone in the lobby.

Other features include car selection, a minimap, music and sound effects, and signing in with an account.

## Built With

- Java
- libGDX and GWT (the game, compiled to run in the browser)
- Spring Boot (the backend server)
- WebSockets (real-time multiplayer)
- Gradle
- AWS (Cognito for sign-in, Elastic Beanstalk for hosting)
- GitHub Actions (automatic builds and deployment)

## Project Layout

- `core/` - the game itself: cars, maps, screens, audio and UI
- `html/` - runs the game in the browser and handles sign-in
- `backend/` - the Spring Boot server that generates tracks and runs multiplayer lobbies
- `assets/` - images and sounds used by the game
- `deployment/` - files used to host the game on AWS
- `docs/` - setup guides and project write-ups

## Running the Game Locally

You need **Java 21** installed. You don't need to install Gradle, since the project includes the Gradle wrapper (`gradlew`).

1. Clone the repository:

   ```
   git clone https://github.com/Dev02kt/King-of-the-Road.git
   cd King-of-the-Road
   ```

2. Start the backend:

   ```
   ./gradlew :backend:bootRun
   ```

3. In a second terminal, start the game:

   ```
   ./gradlew html:superDev
   ```

4. Open http://127.0.0.1:8080/index.html in your browser.

On Windows, use `gradlew.bat` instead of `./gradlew`.

To test multiplayer by yourself, open the game in two browser tabs. Each tab counts as a separate player.

For help setting up the project in IntelliJ, see `docs/IntelliJ IDEA Setup Guide.pdf`.

## Working on the Backend

This section is for developers working on the server in the `backend/` folder.

### How It Works

The backend is a Spring Boot app that runs on port 8081 when you run it locally. It does two jobs:

1. **Generating tracks.** The code in `generation/` builds a random looping track on a grid, then places obstacles on the straight parts of the road. The first few tiles are kept clear so cars don't spawn on top of an obstacle.
2. **Running multiplayer.** The code in `multiplayer/` handles lobbies and races. Players connect over a WebSocket at `/KOTR`, and the server passes each player's position and events on to everyone else in their lobby.

The main files are:

- `GameWebSocketHandler.java` - handles every multiplayer message (creating and joining lobbies, the countdown, and race updates)
- `Lobby.java` - keeps track of the players in one lobby a who has finished or crashed
- `LobbyManager.java` - keeps a list of all the open lobbies
- `GameMapGenerator.java` - creates a new map with a track and obstacles
- `HealthController.java` and `GameMapController.java` - the regular web endpoints
