# java-trainer-backend

The Java trainer server. It serves the course catalog, the theory, and the exercises, checks an answer at once, and remembers which exercises a learner has already solved. The learner’s own code is compiled and run against hidden tests in a separate container with no network.

The catalog has three courses. “From scratch to OOP” goes from variables to classes: six modules and fourteen lessons. “Data streams” continues it: five modules and twenty-two lessons on the `java.util.stream` pipeline. “GoF Patterns” is split into three categories: creational, structural, and behavioral. Factory is the creational pattern, four modules and nine lessons. The structural category is empty for now. Strategy is the behavioral pattern, four modules and ten lessons. A later pattern is a new entry in the matching category. A lesson is a short explanation and a few exercises. There are four exercise types:

- `CHOICE` — pick one option;
- `PREDICT` — what the fragment prints;
- `FILL` — a blank in a line of code;
- `CODE` — your own class or method.

The interface is a separate app. In the local layout it is the sibling directory `frontend`: Vite proxies `/api` to `http://127.0.0.1:8080`.

## Requirements

- Java 21
- Maven 3.9 or newer
- Docker — only for `CODE` exercises

Choice, predict, and fill exercises work without Docker.

## Run

```bash
mvn spring-boot:run
```

The server listens on port 8080. On startup it reads `src/main/resources/content/catalog.yaml` and the course files in `content/courses/`, checks them, and logs whether the sandbox image is present. The database appears in `data` next to the process working directory: the H2 file `data/trainer.mv.db`.

The server looks for the local tag `java-trainer-runner:1`. The sources are in `runner`: `Dockerfile`, `Check.java`, and `RunnerMain.java`. Build the image from the repository root:

```bash
docker build -t java-trainer-runner:1 runner
```

Without that image the courses, the lessons, and the first three exercise types answer as usual. Submitting a `CODE` solution returns 503.

## Tests

```bash
mvn test
```

The tests use an in-memory H2 database and do not call Docker.

## Settings

File `src/main/resources/application.yml`:

| Parameter | Default | Meaning |
| --- | --- | --- |
| `server.port` | `8080` | HTTP port |
| `spring.datasource.url` | `jdbc:h2:file:./data/trainer;DB_CLOSE_ON_EXIT=FALSE;WRITE_DELAY=0` | Progress file |
| `trainer.runner-image` | `java-trainer-runner:1` | Sandbox image |
| `trainer.work-root` | JVM temporary directory | Where the solution and the hidden test are written |

The same values can be set with `SERVER_PORT`, `SPRING_DATASOURCE_URL`, `TRAINER_RUNNER_IMAGE`, and `TRAINER_WORK_ROOT`.

`work-root` must be a path that both the server process and the Docker daemon can see. The daemon mounts the solution directory into the sandbox at that path. Inside the application container the path is fixed: `/var/lib/java-trainer/tmp`, and the host directory is mounted at the same place.

## Learner

There are no accounts. The client invents a UUID and sends it in the `X-Learner-Id` header. For a lesson page the header is optional: without it the server does not know what is already solved and does not return explanations. For progress and for submitting an answer the header is required. An empty value, or a string that is not a UUID, returns 400.

A solved exercise stays solved. Every submission, including a repeat, increases the attempt counter.

## HTTP API

The base path is `/api`. An error is an object `{"message": "..."}`.

The response language is the `Accept-Language` header. `ru` and `en` are supported. The first of those in the list wins. With no header, or for any other language, the response is Russian. Course titles, theory, prompts, explanations, and error messages come back in the chosen language. Code samples, expected answers, and hidden tests are shared: Russian strings inside a program stay as they are, and the English lesson text refers to them. Learner progress is shared and does not depend on the language.

| Code | When |
| --- | --- |
| 400 | Missing field, empty answer, or a UUID that is not valid |
| 404 | No such lesson or exercise |
| 503 | The sandbox was not found, is unavailable, or is busy |

Requests `GET`, `POST`, and `DELETE` are allowed from `http://localhost:5173` and `http://127.0.0.1:5173`.

### Catalog

`GET /api/courses`

```json
[
  {
    "id": "oop",
    "title": "From scratch to OOP",
    "summary": "From the first variable to your own class…",
    "level": "Beginner",
    "accent": "blue",
    "startLabel": "Start with the first variable",
    "moduleCount": 6,
    "lessonCount": 14,
    "exerciseCount": 42,
    "exerciseIds": ["types-var-1"]
  }
]
```

The order matches `catalog.yaml`. `follows` is present only on a course that continues another one. `accent` is one of `blue`, `teal`, `amber`, `violet`: the interface paints the card with it. `exerciseIds` let the client count this course’s progress without requesting every lesson. The list does not contain the right answers.

`GET /api/courses/{id}` returns the outline of one course. An unknown id returns 404.

`GET /api/course` is the outline of the first course in the catalog. Right now that is “From scratch to OOP”.

```json
{
  "id": "oop",
  "title": "From scratch to OOP",
  "summary": "From the first variable to your own class…",
  "level": "Beginner",
  "accent": "blue",
  "startLabel": "Start with the first variable",
  "modules": [
    {
      "id": "types",
      "title": "Variables and types",
      "summary": "How to declare a variable…",
      "lessons": [
        {
          "id": "types-var",
          "title": "The first variable",
          "exerciseIds": ["types-var-1", "types-var-2", "types-var-3"]
        }
      ]
    }
  ]
}
```

A course outline has no lesson text and no right answers. Module and lesson order matches the course file.

### Lesson

`GET /api/lessons/{id}`

Optional header: `X-Learner-Id`.

```json
{
  "id": "types-var",
  "courseId": "oop",
  "courseTitle": "From scratch to OOP",
  "moduleId": "types",
  "moduleTitle": "Variables and types",
  "title": "The first variable",
  "theory": "…",
  "nextLessonId": "types-four",
  "exercises": [
    {
      "id": "types-var-1",
      "type": "CHOICE",
      "prompt": "Which line declares an integer variable…",
      "choices": [{ "id": "a", "text": "int x == 7;" }],
      "solved": false
    }
  ]
}
```

Exercise fields depend on the type. `PREDICT` has `code`, `FILL` has a `template` with `___` blanks, and `CODE` has `fileName` and a `starter`. In the lesson, `explanation` is present for an exercise that is already solved. Empty fields are omitted from the JSON: the first lesson has no `previousLessonId`, and the last lesson has no `nextLessonId`. The correct choice, the accepted answers, the blank lists, and the hidden test are not part of this response.

### Submission

`POST /api/submissions`

The `X-Learner-Id` header is required.

```json
{ "exerciseId": "types-var-1", "answer": { "choiceId": "b" } }
```

The `answer` body by type:

| Type | Field |
| --- | --- |
| `CHOICE` | `choiceId` — the option id |
| `PREDICT` | `text` — the expected output |
| `FILL` | `blanks` — an array of strings, one per blank, left to right |
| `CODE` | `code` — the full source, at most 16,000 characters |

The server response:

```json
{
  "correct": true,
  "message": "Correct.",
  "explanation": "Write the type int first…",
  "attempts": 1,
  "solved": true
}
```

The explanation is included in every submission response. For a wrong `PREDICT` or `FILL`, `message` contains the expected answer.

Output comparison strips Windows newlines and spaces at the end of lines. A blank is compared, after trimming, with any accepted answer; inside an expression that has no quotes, spaces inside the text are ignored.

### Progress

`GET /api/progress` returns this learner’s records:

```json
{
  "entries": [
    { "exerciseId": "types-var-1", "solved": true, "attempts": 2 }
  ]
}
```

`DELETE /api/progress` erases all progress for this learner and returns an empty 200. The courses themselves do not change.

`DELETE /api/courses/{id}/progress` erases only the exercises of that course. Progress in other courses stays. An unknown course returns 404.

## How the courses are laid out

The catalog is `src/main/resources/content/catalog.yaml`. It lists file names in order. The Russian courses live in `content/courses/`, and the English courses live in `content/i18n/en/` under the same names. The server reads both languages once at startup and checks that the translation matches the Russian course in ids, code, answers, starters, and hidden tests. After an edit, restart the process: a broken file keeps the application from starting.

A new course is a pair of yaml files plus a line in the catalog. Course, module, lesson, and exercise ids are unique inside a file and across courses: progress and the lesson address are shared by the whole application. A course must have `id`, `title`, `summary`, `level`, and `accent`. `follows` and `startLabel` may be omitted. A course lists either `modules` or `groups`. A group has `id`, `title`, `summary`, and `patterns`. A pattern has its own `id`, `title`, `summary`, and `modules`. “GoF Patterns” uses three groups: creational, structural, and behavioral. The structural group has an empty `patterns` list until a pattern is added there. The other courses keep a flat `modules` list. The outline still includes that flat `modules` list so progress can walk every lesson. A lesson inside a group also returns `groupId`, `groupTitle`, `patternId`, and `patternTitle`.

“From scratch to OOP”:

| Module | Lessons |
| --- | --- |
| Variables and types | The first variable, Four common types, Assignment |
| Conditions | if and else, And, or, not |
| Loops | The for loop, The while loop |
| Methods | Your own method, Several return statements |
| Arrays | An array, Walking an array |
| Classes and objects | Class and object, Fields and methods, Constructor |

“Data streams”:

| Module | Lessons |
| --- | --- |
| The pipeline | What a stream is, Sources, Two phases of a pipeline, A lambda and a method reference |
| Intermediate operations | filter, map, flatMap, distinct and sorted, limit and skip, takeWhile and dropWhile |
| Terminal operations | count, sum, min, and max, anyMatch, allMatch, noneMatch, findFirst and findAny, reduce, collect, groupingBy and partitioningBy |
| Pipeline rules | One pass and non-interference, Laziness and short-circuiting, Encounter order, Parallel mode |
| Practice | iterate, generate, and concat, Combined tasks |

“GoF Patterns” keeps each pattern inside its category. The categories are creational, structural, and behavioral. Structural has no pattern yet.

Creational, Factory:

| Module | Lessons |
| --- | --- |
| A simple factory | `new` is copied, One class creates the tariff |
| Factory method | A child class keeps the shared behavior, The method that creates the product, A static method with a name |
| Abstract factory | A tariff and a box are a family, A factory for the family |
| Where a factory stops | Three different factories, When a factory is unnecessary |

Behavioral, Strategy:

| Module | Lessons |
| --- | --- |
| A growing choice | One operation, many rules, Classes do not hide the choice |
| The contract | The interface, A class fulfills the contract |
| Strategy | The context, Who chooses the strategy, Replacing it at runtime |
| Practice and limits | Where if stays, Comparator in the library, When a strategy is unnecessary |

Ids of modules, lessons, exercises, and choices are lowercase Latin letters, digits, and hyphens: `types-var-1`. An id appears once in its own list, and lessons and exercises are also unique across courses. Every module has a non-empty `title` and `summary`. A lesson has `title`, `theory`, and at least one exercise. An exercise must have `prompt` and `explanation`.

The sketch below shows the four types. The fragments come from the course and, for brevity, sit in one lesson.

```yaml
id: oop
title: From scratch to OOP
summary: From the first variable to your own class.
level: Beginner
accent: blue
startLabel: Start with the first variable
modules:
  - id: types
    title: Variables and types
    summary: How to declare a variable, and how the types differ.
    lessons:
      - id: types-var
        title: The first variable
        theory: |
          Lesson text. Code fragments are ordinary Markdown blocks.
        exercises:
          - id: types-var-1
            type: CHOICE
            prompt: Which line declares an integer variable `x` with the value 7?
            explanation: |
              The type `int` comes first, then the name, then `=` and the value.
            choices:
              - id: a
                text: "int x == 7;"
              - id: b
                text: "int x = 7;"
            correctId: b

          - id: types-var-2
            type: PREDICT
            prompt: What does this fragment print?
            explanation: |
              `int b = a` copies the number.
            code: |
              int a = 3;
              int b = a;
              a = 10;
              System.out.println(b);
            answers:
              - "3"

          - id: types-var-3
            type: FILL
            prompt: Declare an integer variable `year` with the value 2026.
            explanation: |
              Write a whole number without quotes.
            template: "int year = ___;"
            blanks:
              - ["2026"]

          - id: types-assign-3
            type: CODE
            prompt: |
              The method `next` takes an integer `n` and returns the number one greater.
            explanation: |
              Returning `n + 1` is enough.
            fileName: Solution.java
            starter: |
              public class Solution {
                  public static int next(int n) {
                      return 0;
                  }
              }
            hiddenTest: |
              public class HiddenTest {
                  public static void main(String[] args) {
                      jt.Check.eq(Solution.next(0), 1, "next(0)");
                      jt.Check.eq(Solution.next(4), 5, "next(4)");
                      jt.Check.eq(Solution.next(-2), -1, "next(-2)");
                      jt.Check.ok();
                  }
              }
```

Further checks on the file:

- a `CHOICE` has at least two options, and `correctId` matches one of them;
- a `PREDICT` has a non-empty `code` and at least one entry in `answers`;
- the number of `___` markers in `template` matches the number of lists in `blanks`, and every list is non-empty;
- `fileName` matches `Name.java`: the name starts with a letter or `_` and then contains letters, digits, and `_`;
- the starter contains `class` with the same name as the file;
- the hidden test calls `jt.Check.ok()`.

The learner does not declare a package. The class sits in the default package, and the file name matches the public class.

## Checking the learner’s code

The server writes the solution and `HiddenTest.java` into temporary directories and starts a container. At most two such checks run at once. If both slots stay busy for longer than 30 seconds, the client receives 503.

The container is started with:

- `--network none`
- `--read-only`, with writes only to a `tmpfs` on `/tmp` of 256 MiB
- `--memory 512m` and the same limit including swap
- `--cpus 1`, `--pids-limit 64`
- `--cap-drop ALL` and `no-new-privileges`
- the solution directory mounted at `/work` read-only, and the hidden test at `/hidden`

The outer wait is 25 seconds, after which the container is stopped. The image itself limits the test run to eight seconds. It prints one JSON object to standard output. `{"status":"ok"}` means the solution is correct. Any other `status` is a failure; the text comes from `message`.

A hidden test calls `jt.Check.eq(actual, expected, label)` and finishes with `jt.Check.ok()`. The class `jt.Check` is already in the image. The learner does not write it and does not see the test text.

## Application image

The `Dockerfile` is built from the directory that contains `backend/` and `frontend/` side by side:

```bash
docker build -f backend/Dockerfile -t java-trainer .
```

The image contains the JAR and the frontend dependencies. On startup the frontend is built again and listens on port 5173. The API stays on 8080. `CODE` exercises also need the image `java-trainer-runner:1` on the host daemon.

```bash
docker run --rm \
  -p 5173:5173 \
  -p 8080:8080 \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v /var/lib/java-trainer/tmp:/var/lib/java-trainer/tmp \
  -v java-trainer-data:/var/lib/java-trainer/data \
  java-trainer
```

The Docker socket lets the server start the sandbox on the host daemon. The directory `/var/lib/java-trainer/tmp` is mounted at the same path as on the host: the daemon places the solution files into the sandbox at the path the process inside the container wrote down. Progress is stored in the volume `java-trainer-data`.
