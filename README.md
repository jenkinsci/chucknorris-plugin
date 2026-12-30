# Chuck Norris plugin for Jenkins

[![Jenkins Plugin](https://img.shields.io/jenkins/plugin/v/chucknorris.svg)](https://plugins.jenkins.io/chucknorris)
[![GitHub release](https://img.shields.io/github/release/jenkinsci/chucknorris-plugin.svg?label=changelog)](https://github.com/jenkinsci/chucknorris-plugin/releases/latest)
[![Jenkins Plugin Installs](https://img.shields.io/jenkins/plugin/i/chucknorris.svg?color=blue)](https://plugins.jenkins.io/chucknorris)

<a href="https://jenkins.io">
    <img width="400" src="https://www.jenkins.io/images/jenkins-logo-title-dark.svg" alt="Jenkins logo"> 
</a>

## What it is

This plugin adds an absolutely delightful feature to Jenkins:
depending if your build succeeds, fails, or is unstable,
it will show a picture of Chuck Norris *auto-adapting* (that's right, computer science it is!) to the build result!

Seeing that, already many thousands (yes, *thousands*!) of people have decided to take the plunge and install this plugin to finally see the light.
Why not you?

## Table of Contents

- [Download & Installation](#download--installation)
- [Usage](#usage)
  - [Freestyle / Maven Jobs](#freestyle--maven-jobs)
  - [Pipeline Jobs](#pipeline-jobs)
  - [Streaks](#streaks)
  - [Global settings](#global-settings)
  - [Custom facts](#custom-facts)
  - [List view column](#list-view-column)
  - [Fact of the day](#fact-of-the-day)
  - [REST API](#rest-api)
- [Screenshots](#screenshots)
- [Release Notes](#release-notes)
- [Testimonials](#testimonials)
- [Localization](#localization)
- [Credits](#credits)
- [Maintainer](#maintainer)

## Download & Installation

Install this plugin from the Jenkins Plugin Manager (_Manage Jenkins > Plugins > Available plugins_),
or download the [latest .hpi](https://updates.jenkins.io/latest/chucknorris.hpi) and upload it via _Manage Jenkins > Plugins > Advanced settings_.

## Usage

### Freestyle / Maven jobs

1.  Open the job’s configuration page, click **Add post-build action**, and select **Activate Chuck Norris**.
2.  Save the configuration.
3.  Run a build. After it completes, Chuck Norris (along with a random quote) will appear on the job and build pages.

With [Job DSL](https://plugins.jenkins.io/job-dsl/), including jobs created through Configuration as Code, use the `chuckNorris` symbol:

```groovy
freeStyleJob('my-app') {
    publishers {
        chuckNorris()
    }
}
```

### Pipeline jobs

Add the `chuckNorris()` step to your Jenkinsfile:

```groovy
pipeline {
    agent any
    stages {
        stage('Build') {
            steps {
                echo 'Building...'
            }
        }
    }
    post {
        always {
            chuckNorris()
        }
    }
}
```

Put `chuckNorris()` in `post { always { ... } }` so Chuck reacts to the final build result.
Calling the step more than once in a run is fine: the latest call replaces the earlier fact.

The step prints the fact to the build log and returns it, so you can reuse it elsewhere:

```groovy
post {
    always {
        script {
            def chuck = chuckNorris()
            echo "Today's wisdom: ${chuck.text}"
            echo "Chuck's picture: ${chuck.url}"
        }
    }
}
```

The returned value has three fields:

| Field | Value |
|---|---|
| `text` | The fact, in the controller's language. |
| `style` | Chuck's mood for the build: `THUMB_UP`, `ALERT`, `BAD_ASS` or `DISAPPOINTED`, the same as `style` in the build's `api/json`. |
| `url` | The absolute URL of Chuck's picture for that mood, such as `https://jenkins.example.com/plugin/chucknorris/images/thumb_up.png`. It is served by the plugin, so it still works after the build is deleted. It is `null` when the Jenkins URL is not set in **Manage Jenkins > System**. |

The value still works as the fact itself, so a Jenkinsfile written for older versions keeps working: `echo chuck`,
`"${chuck}"` and steps that take a text argument all get the fact.

Two options tune what the step does. Both default to the behaviour above:

| Option | Default | Effect |
|---|---|---|
| `quiet` | `false` | `chuckNorris(quiet: true)` prints nothing to the build log. The fact is still shown on the build page and the job page, and returned. |
| `showImage` | `true` | `chuckNorris(showImage: false)` shows only the fact on the build page and the job page, without Chuck's image. |

Once the build has a Chuck Norris fact, notification steps can read
`CHUCK_NORRIS_FACT` for the fact text and `CHUCK_NORRIS_MOOD` for the mood
(for example, `THUMB_UP`). Both variables are unset until the build has a fact.

### Moods

| Build result          | Chuck's mood                 |
|-----------------------|------------------------------|
| Success               | Thumbs up                    |
| Unstable / running    | Alert                        |
| Failure               | Bad ass                      |
| Aborted / not built   | Disappointed                 |

The built-in fact matches the mood too: a successful build gets a victory fact ("Chuck Norris writes code that
optimizes itself."), a failed build a roundhouse fact about broken code and bugs, an unstable build a fact about tests
and reliability, and an aborted build a fact about stopping things. Other results (not built) get any fact. A Pipeline
that is still running and has not failed counts as successful, so call `chuckNorris()` in a `post` section to match the
final result.

The facts for each result are listed by key, one per line, in `FactGenerator.success.properties`,
`FactGenerator.failure.properties`, `FactGenerator.unstable.properties` and `FactGenerator.aborted.properties`, next to
`FactGenerator.properties`:

```properties
# Chuck Norris writes code that optimizes itself.
fact.7
```

A key means the same fact in every language, so the translations need no change. To add a fact to a result, add its key
to that file. If a file is missing or lists no facts, builds with that result pick from all the facts.

### Streaks

Chuck also comments on the build streak, under the fact on the build and project pages:

| Builds                                  | Message                                          |
|-----------------------------------------|--------------------------------------------------|
| 3 or more successful builds in a row    | 10 green builds in a row. Chuck approves.        |
| 3 or more failed builds in a row        | 4 failures in a row. Chuck is losing patience.   |
| A success after 2 or more failures      | Back to green after 3 failures.                  |

An unstable or aborted build ends a streak. Chuck looks back at most 100 builds, so a longer streak shows as "100+".

### Global settings

Under **Manage Jenkins > Appearance > Chuck Norris**, administrators can change Chuck for the whole controller:

| Setting | Default | Effect |
|---|---|---|
| **Enable for all jobs** | off | Every build of every job gets a fact, without the post-build action or the step. The fact matches the build result and is printed at the end of the build log. Builds that already got a fact from the post-build action or the step keep it, with the step's options. |
| **Image size** | Medium | How tall Chuck's image is on the build page and the job page: Small (up to 160px), Medium (up to 268px) or Large (up to 400px). |
| **Fact only, without the image** | off | The build page and the job page show only the fact, never the image, even for a step called with `showImage: true`. |

Image size and fact only are read when a page is shown, so they apply to older builds too.

With [Configuration as Code](https://plugins.jenkins.io/configuration-as-code/):

```yaml
appearance:
  chuckNorris:
    enableForAllJobs: true
    imageSize: SMALL
    factOnly: false
```

### Custom facts

Administrators can add their own facts, for example team in-jokes, under **Manage Jenkins > Appearance > Chuck Norris**,
one per line. Builds pick from them as well as the built-in facts. Custom facts are not filtered by the build result:
any build can get one, whatever its result. Tick
**Use only the custom facts** to leave the built-in ones out (while the list is empty, builds still use the built-in
facts).

Custom facts are shown as written, in every language, and HTML-escaped like the built-in ones. A build keeps the text of
the fact it picked, so editing the list later does not change older builds.

With [Configuration as Code](https://plugins.jenkins.io/configuration-as-code/):

```yaml
appearance:
  chuckNorris:
    customFacts: |-
      Chuck Norris reviews his own pull requests.
      Chuck Norris's builds are never flaky.
    customFactsOnly: true
```

#### Folder facts

With the [Folders plugin](https://plugins.jenkins.io/cloudbees-folder/), a folder can have its own facts, under
**Chuck Norris** in the folder configuration. Jobs in the folder pick from them, from the facts of the parent folders
and from the global ones. Check **Use only these facts** to leave out everything above the folder, including the
built-in facts.

### List view column

Add the **Chuck Norris** column to a list view (*Edit View > Columns > Add column*) to see Chuck's mood for each
job's last completed build at a glance. Hover the picture to read that build's fact. Jobs whose last completed build
has no fact leave the cell empty. Sorting by the column groups jobs by mood.

New views don't get the column; add it to the views where you want it. With Configuration as Code it is
`chuckNorris` in a list view's `columns`.

### Fact of the day

In a list view, open **Edit View**, select **Chuck Norris fact of the day**, and save.
The sidebar shows one built-in fact in the viewer's language. It changes at midnight in the
Jenkins controller's time zone. The widget is off by default and works independently of the
Chuck Norris column, even in an empty view. With Configuration as Code, use
`chuckNorrisDailyFact` in the list view's `properties`.

### REST API

A build's remote API carries Chuck's fact and mood, so dashboards, chat bots and build monitors can show them too.
Open `/job/<job>/<build>/api/json` and look for the action with
`"_class": "hudson.plugins.chucknorris.RoundhouseAction"`:

```json
{
  "_class": "hudson.plugins.chucknorris.RoundhouseAction",
  "fact": "Chuck Norris can divide by zero.",
  "factIndex": 7,
  "style": "THUMB_UP"
}
```

`fact` is in the language of the request (its `Accept-Language` header), `factIndex` points to the same fact in every
language, and `style` is the mood: `THUMB_UP`, `ALERT`, `BAD_ASS` or `DISAPPOINTED`.
For a [custom fact](#custom-facts), `fact` is its text as written and `factIndex` is `null`.

### Screenshots

| Success | Unstable |
|---------|----------|
| ![Successful build: Chuck gives a thumbs up](docs/images/build-success.png) | ![Unstable build: Chuck is on alert](docs/images/build-unstable.png) |
| **Failure** | **Aborted / not built** |
| ![Failed build: Chuck is bad ass](docs/images/build-failure.png) | ![Aborted build: Chuck is disappointed](docs/images/build-aborted.png) |

The fact of the latest build also appears on the job page, and Chuck works with the dark theme too:

| Job page | Dark theme |
|----------|------------|
| ![Job page showing the latest fact](docs/images/project-page.png) | ![Failed build in the dark theme](docs/images/build-failure-dark.png) |

The step also prints the fact to the build log:

![Console output with the Chuck Norris fact](docs/images/console-log.png)

## Release Notes

See [GitHub Releases](https://github.com/jenkinsci/chucknorris-plugin/releases).

## Testimonials

-   Uncle Bob Martin said ChuckNorris Plugin [is *very* motivating](https://x.com/unclebobmartin/status/10741488856).

## Localization

Facts are displayed in the user's browser locale when available. Supported languages:

- English (default)
- Italian
- German
- Brazilian
- European Portuguese
- Russian
- Dutch
- Simplified Chinese
- Traditional Chinese
- Spanish
- French
- Japanese

The plugin's own text is translated into the same languages: the post-build action and step names, and the lines it writes to the build log. The fact line in the **Console Output** page is shown in the viewer's language, the same as on the build page. The plain text log (*View as plain text*, `consoleText`) and the value returned by `chuckNorris()` use the Jenkins controller's language, because they are produced before anyone views them.

Contributions of new translations are welcome — see the `FactGenerator.properties` (facts) and `Messages.properties` (plugin text) files under `src/main/resources`.

## Credits

* [Chuck Norris 'The Programmer' facts](https://web.archive.org/web/2020/http://www.codesqueeze.com/the-ultimate-top-25-chuck-norris-the-programmer-jokes)
* [Emotional Jenkins Plugin](https://plugins.jenkins.io/emotional-jenkins-plugin/).

## Maintainer

This plugin is actively maintained. Co-contributors and feedback are welcome — please open an issue or pull request.

---

[Jenkins community](https://www.jenkins.io/participate/) • [Report a bug](https://github.com/jenkinsci/chucknorris-plugin/issues)
