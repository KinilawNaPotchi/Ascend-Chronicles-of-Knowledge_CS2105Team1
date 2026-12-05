# ✦ ASCEND: CHRONICLES OF KNOWLEDGE
### A Turn-Based Educational Adventure Game

**Recover your memories. Challenge your knowledge. Uncover the truth.**

---

## About the Game

**Ascend: Chronicles of Knowledge** is a Java-based, turn-based educational adventure game that combines academic challenges with fantasy-inspired storytelling and RPG mechanics.

Players take on the role of a mysterious being who has lost their memories after a powerful entity shattered them into three fragments. Scattered across different dimensions, these fragments are guarded by powerful beings who will challenge the player's knowledge in Mathematics, Science, and Programming.

Through a series of question-based battles, players must defeat each guardian, recover their lost memories, and uncover the truth behind their forgotten identity.

But there is more to this journey than meets the eye. Every recovered fragment brings the player one step closer to a mystery that may be much bigger than the universe itself.

**Do you have what it takes to reclaim what was lost?**

---

## Game Features

- **Interactive Storyline** – Experience an original fantasy-inspired narrative through dialogue boxes and cutscenes.
- **Three Unique Dimensions** – Explore Mathematics, Science, and Programming, each with its own visual theme and guardian.
- **Question-Based Battles** – Test your knowledge through multiple-choice and typed-answer questions.
- **Turn-Based Combat** – Take turns challenging opponents through academic questions and battle actions.
- **Progressive Difficulty** – Face increasingly challenging questions and stronger guardians as you advance.
- **Ultimate Moves** – Unleash powerful attacks when a combatant reaches the critical 5 HP threshold.
- **Memory Collection** – Defeat the guardians and retrieve the fragments needed to restore your identity.
- **Character Dialogue** – Discover the personalities and stories of the characters through in-game interactions.

---

## The Three Dimensions

Each dimension presents a different academic challenge, environment, and guardian.

### 1. Mathematics Dimension

**Theme:** Cosmic / Universe

A mysterious dimension inspired by the vastness of the universe, filled with celestial bodies, constellations, and cosmic energy.

- **Guardian:** Infinitra
- **Weapon:** Star
- **Challenge:** Mathematics questions

Prove your logical thinking and problem-solving abilities against a guardian who embodies the concept of infinity.

### 2. Science Dimension

**Theme:** Futuristic / Robotics

A technologically advanced dimension characterized by sleek white environments, futuristic laboratories, and sophisticated machinery.

- **Guardian:** GENEXIS
- **Weapon:** Missile
- **Challenge:** Science questions

Put your understanding of scientific concepts to the test against a highly advanced robotic guardian.

### 3. Programming Dimension

**Theme:** Artificial Intelligence / Digital World

A digital dimension inspired by modern AI assistants, featuring corrupted interfaces, virtual environments, and unexpected system errors.

- **Guardian:** ChatWise
- **Weapon:** Error
- **Challenge:** Programming questions

Navigate the digital chaos and challenge an AI-inspired guardian whose responses are not always as helpful as they seem.

---

## Gameplay

**Chronicles of Knowledge** uses a turn-based, question-driven battle system.

During battles:

1. A question appears in the designated question panel.
2. The player answers through multiple-choice options or a typed response, depending on the question.
3. The battle progresses based on the player's answer.
4. Opponents present their own challenges as the battle continues.
5. Both the player and the opponent have health points (HP) that determine the battle's outcome.

### Ultimate Moves

When either the player or the boss reaches **5 HP**, an ultimate move can be unleashed.

These special attacks add an exciting twist to battles and can become a decisive moment in the fight.

### Difficulty Progression

As players advance through the dimensions, the challenges become increasingly difficult. Each guardian presents a greater test of knowledge and strategy.

---

## Storyline

Once, there existed a being with extraordinary intelligence and knowledge beyond the comprehension of ordinary life.

However, an entity known as **The Cosmic Arbiter** feared the consequences of allowing a single being to possess such immense knowledge.

To preserve what it believed to be the balance of the universe, the entity shattered the being's memories into three fragments and scattered them across different dimensions.

Stripped of their memories and physical form, the being awakens as a spirit in the Consciousness Realm.

With the guidance of a mysterious guardian named **Remnis**, the player must travel through the three dimensions, overcome their guardians, and recover the fragments of their forgotten past.

But as the memories return, a greater mystery begins to unfold.

**Is reclaiming one's memories truly the end of the journey?**

---

## Educational Objectives

The game aims to make learning more engaging through interactive gameplay and knowledge-based challenges.

It focuses on three academic areas:

| Dimension | Academic Coverage |
|---|---|
| Mathematics | Mathematical concepts, calculations, logic, and problem-solving |
| Science | Physics, Chemistry, Biology, and scientific concepts |
| Programming | Programming fundamentals, syntax, Object-Oriented Programming, Git, and Data Structures and Algorithms |

By integrating academic questions into an adventure-style game, players can practice recalling concepts, applying knowledge, and solving problems in an interactive environment.

---

## OOP Concepts

| OOP Concept | How It Is Used |
|---|---|
| Classes and Objects | `Character`, `Boss`, and `BattleManager` model the game's characters and battle logic. |
| Methods | `submitAnswer()`, `takeDamage()`, and `heal()` perform game actions. |
| Encapsulation | `Character` protects its health fields and changes health through methods. |
| Inheritance | `Boss` and `MainCharacter` extend `Character`. |
| Polymorphism | Different enemy types and weapons can implement attacks or behaviors differently. |
| Abstraction | The `BattleView` interface defines updates that battle screens must handle. |
| Exception Handling | `BattleResourceManager` handles file-reading errors, while invalid answers return `INVALID_CHOICE`. |
| Array/Data Handling | Lists track questions, maps store scores and question data, and `SaveManager` saves progress as JSON. |

---

## Technologies Used

- **Java** – Primary programming language.

### Libraries and Dependencies

| Library / API | Version | Purpose |
|---|---|---|
| Gson (`com.google.code.gson:gson`) | 2.13.2 | JSON parsing and serialization for game data and save files |
| Java Swing / AWT | JDK 17 | Graphical user interface and rendering |
| Java Sound API (`javax.sound.sampled`) | JDK 17 | Sound effects and background music |
| Java ImageIO | JDK 17 | Image loading |
| Java NIO | JDK 17 | File handling and file locking for save data |
| Java Concurrency (`java.util.concurrent`) | JDK 17 | Background tasks and threading |
| Java Preferences / Logging | JDK 17 | User settings and logging |

**Requirements:** JDK 17+ and Maven. Gson is downloaded automatically through Maven.

## UML Class Diagram

```mermaid
classDiagram
    namespace Frontend {
        class MainMenu {
            -screens: CardLayout
            -menuPanel: MainMenuPanel
            -mathPortalPanel: MathPortalPanel
            +MainMenu()
            -showPortalSelection()
            -selectMathBoss(number)
        }

        class MainMenuPanel {
            -settings: Preferences
            -onMusicChanged: Runnable
            -click: Clip
            +MainMenuPanel(...)
            -showSettings()
        }

        class ProfileScreenPanel {
            -usernameField: JTextField
            -ageField: JTextField
            +focusUsername()
            +setTypingSound(...)
        }

        class TitleScreenPanel {
            -backgroundImage: BufferedImage
            -titleImage: BufferedImage
            +TitleScreenPanel(onAdvance)
        }

        class OpeningStoryPanel {
            -slide: int
            +reset()
            +focusNext()
        }

        class PortalSelectionPanel {
            -portals: JButton[]
            -phase: double
            +PortalSelectionPanel(...)
        }

        class MathPortalPanel {
            -profile: Preferences
            -defeated: int
            +focusCurrentBoss()
            +recordBossVictory(number)
        }

        class BattleScreen {
            +open(owner, category, number, saves, onExit)
            +main(args)
        }

        class BattlePanel {
            -session: BattleSession
            -category: Category
            -outcome: Outcome
            +BattlePanel(category, number, saves, onExit)
            -answer(value)
            -exit()
        }

        class BattleSession {
            -battle: BattleManager
            -saves: SaveManager
            -deadline: ScheduledFuture
            ~start(category, number)
            ~answer(text, time)
            ~skill(choice)
            ~close()
        }

        class BattleArena {
            -category: Category
            -heroHP: int
            -bossHP: int
            -pending: ArrayDeque
            ~prepare(hero, boss)
            ~animate(motion, target, amount)
            ~cancel()
        }

        class FontManager {
            +loadFont(file, size) Font
            +regular(size) Font
            +bold(size) Font
            +applyGlobalFont()
        }
    }

    namespace BackendBattle {
        class BattleManager {
            -resourceManager: BattleResourceManager
            -saves: SaveManager
            -phase: Phase
            +startBattle(category, number, view) boolean
            +submitAnswer(response)
            +chooseSkill(choice)
            +leaveBattle()
        }

        class BattleView {
            <<interface>>
            +showDialogue(text)
            +showStatus(status)
            +showPreview(question)
            +showBattleEnd(name, won)
        }

        class BattleHealth {
            -mainCharacter: MainCharacter
            -boss: Boss
            +damageBoss(amount) int
            +healMainCharacter(amount) int
            +isBattleOver() boolean
        }

        class BattleCombat {
            -health: BattleHealth
            -skill: int
            -burnTicksLeft: int
            ~dealAnswerDamage(correct, elapsed) int
            ~skillReady() boolean
            ~useSkill(choice)
            ~finishTurn()
        }

        class BattleResourceManager {
            -questionBanks: Map
            +getQuestionID(category, number, shown) int
            +getQuestion(id) String
            +getAnswer(id) String
            +getBossBeforeDialog(category, number) String
        }

        class SaveManager {
            -folder: Path
            -activeId: UUID
            +accountExists() boolean
            +newGame(username, age, name, replace) Player
            +currentPlayer() Player
            +recordVictory(id, category, number) Victory
        }

        class Player {
            -username: String
            -characterName: String
            -level: int
            +characterName() String
            +level() int
        }

        class Story {
            +lines(scene) List~Line~
        }
    }

    namespace BackendModel {
        class Character {
            -name: String
            -maxHP: int
            -currentHP: int
            +takeDamage(amount) int
            +heal(amount) int
            +isAlive() boolean
        }

        class MainCharacter {
            -level: int
            +MainCharacter(name, level)
            +displayDetails()
        }

        class Boss {
            -category: Category
            -finalBoss: boolean
            +getCategory() Category
            +isFinalBoss() boolean
        }

        class BossManager {
            -bosses: List~Boss~
            +getBosses(category) List~Boss~
            +getBoss(category, number) Boss
        }

        class Category {
            <<enumeration>>
            MATHEMATICS
            SCIENCE
            PROGRAMMING
        }

        class Main {
            +main(args)
        }
    }

    namespace Terminal {
        class TerminalGame {
            -resourceManager: BattleResourceManager
            -saves: SaveManager
            +main(args)
            +play()
            +bossChoice(category)
            +showDialogue(text)
        }

        class PlayerAccount {
            +accountExists() boolean
            +createAccount(username, age, name)
        }
    }

    Character <|-- MainCharacter
    Character <|-- Boss

    BattleView <|.. BattleSession
    BattleView <|.. TerminalGame

    SaveManager *-- Player
    BossManager o-- Boss
    Boss --> Category

    BattleManager ..> BattleResourceManager
    BattleManager ..> SaveManager
    BattleManager *-- BattleHealth
    BattleManager *-- BattleCombat

    BattleHealth --> MainCharacter
    BattleHealth --> Boss

    BattleResourceManager ..> Category
    SaveManager ..> Category

    BattleSession --> BattleManager
    BattleSession --> SaveManager
    BattlePanel *-- BattleSession
    BattlePanel *-- BattleArena
    BattleScreen ..> BattlePanel

    MainMenu *-- MainMenuPanel
    MainMenu *-- ProfileScreenPanel
    MainMenu *-- TitleScreenPanel
    MainMenu *-- OpeningStoryPanel
    MainMenu *-- PortalSelectionPanel
    MainMenu *-- MathPortalPanel

    MathPortalPanel ..> BattleScreen

    TerminalGame ..> BattleManager
    TerminalGame ..> SaveManager
    TerminalGame ..> BattleResourceManager
    PlayerAccount ..> SaveManager

    Main ..> MainCharacter

    MainMenuPanel ..> FontManager
    PortalSelectionPanel ..> FontManager
    OpeningStoryPanel ..> FontManager
```


*Shows main Java classes with selected attributes and methods; nested helper types and some signatures are omitted for readability.*

---

## Development Team

Developed by:

- Babao, Althea Clarine L.
- Castillo, Endrea Collin B.
- Magbojos, Karenza Arabela C.
- Serrano, Noah V.

**Institution:** Batangas State University - The National Engineering University (Alangilan Campus)  
**Course / Section:** Object-Oriented Programming CS-2105  
**Academic Year:** 2026–2027

---

## Development Schedule

| **Week** | **Activity** | **Expected Output** |
|---|---|---|
| Week 1 (October 6, 2026) | Brainstormed project concepts, titles, and storyboards based on Java and Object-Oriented Programming principles. | Initial project concepts, proposed titles, and storyboards. |
| Week 2 (November 3, 2026) | Received project approval and identified the need for further research. Developed the initial storyline, characters, and game concept. | Approved project proposal and initial game concept. |
| Week 3 (November 8–9, 2026) | **Day 1:** Started backend development and conceptualized the frontend design. **Day 2:** Completed the opening and ending cutscene scripts, character dialogues, and battle scripts. Gathered supporting research evidence for the project's rationale. | **Day 1:** Initial backend implementation and frontend design concept. **Day 2:** Completed initial game scripts and supporting research materials. |
| Week 4 (November 19, 2026) | Finalized character designs, drafted the game interface, and conducted initial testing through the terminal. | Finalized character designs, initial interface layout, and tested game prototype. |
| Week 5 (November 25–26, 2026) | Incorporated visual assets, including fonts and images, refined game mechanics, and developed the game's sound design. | Integrated visual and audio assets and improved game mechanics. |
| Week 6 (December 4–5, 2026) | Enhanced visual and audio effects, refined sound effects and graphics, updated the game logo, integrated the backend and frontend, and completed the game assets.| Improved visual and audio presentation, updated game logo, completed assets, and integrated game components.|

---

## Project Information

| Detail | Description |
|---|---|
| Project Name | Ascend: Chronicles of Knowledge |
| Genre | Educational RPG / Turn-Based Adventure |
| Programming Language | Java |
| Game Style | 8-bit / Retro-inspired |
| Core Mechanic | Question-Based Turn-Based Combat |
| Academic Areas | Mathematics, Science, Programming |
| Platform | Desktop |

---

## License

This project was developed for educational purposes as part of an academic programming project.

---

<p align="center">

**✦ Every answer brings you closer to the truth. ✦**

*Your memories are scattered. Your journey awaits.*

**ASCEND: CHRONICLES OF KNOWLEDGE**

</p>
