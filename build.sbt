lazy val scala212 = "2.12.21"
lazy val scala3 = "3.8.3"

ThisBuild / crossScalaVersions := Seq(scala212, scala3)
ThisBuild / scalaVersion := scala212

ThisBuild / developers := List(
  Developer(
    "sbt-pull-request-validator",
    "Sbt Pull Request Validator Contributors",
    "",
    url("https://github.com/sbt/sbt-pull-request-validator/graphs/contributors")
  )
)

// So that publishLocal doesn't continuously create new versions
def versionFmt(out: sbtdynver.GitDescribeOutput): String = {
  val snapshotSuffix =
    if (out.isSnapshot()) "-SNAPSHOT"
    else ""
  out.ref.dropPrefix + snapshotSuffix
}

def fallbackVersion(d: java.util.Date): String = s"HEAD-${sbtdynver.DynVer timestamp d}"

ThisBuild / version := dynverGitDescribeOutput.value.mkVersion(versionFmt, fallbackVersion(dynverCurrentDate.value))
ThisBuild / dynver := {
  val d = new java.util.Date
  sbtdynver.DynVer.getGitDescribeOutput(d).mkVersion(versionFmt, fallbackVersion(d))
}

ThisBuild / githubWorkflowBuild := Seq(WorkflowStep.Sbt(List("test", "scripted")))

ThisBuild / githubWorkflowTargetTags ++= Seq("v*")
ThisBuild / githubWorkflowPublishTargetBranches :=
  Seq(
    RefPredicate.StartsWith(Ref.Tag("v")),
    RefPredicate.Equals(Ref.Branch("main"))
  )
ThisBuild / githubWorkflowPublish := Seq(
  WorkflowStep.Sbt(
    commands = List("ci-release"),
    name = Some("Publish project"),
    env = Map(
      "PGP_PASSPHRASE" -> "${{ secrets.PGP_PASSPHRASE }}",
      "PGP_SECRET" -> "${{ secrets.PGP_SECRET }}",
      "SONATYPE_PASSWORD" -> "${{ secrets.SONATYPE_PASSWORD }}",
      "SONATYPE_USERNAME" -> "${{ secrets.SONATYPE_USERNAME }}"
    )
  )
)

ThisBuild / githubWorkflowOSes := Seq("ubuntu-latest", "macos-latest")

ThisBuild / githubWorkflowJavaVersions := Seq(
  JavaSpec.temurin("8"),
  JavaSpec.temurin("11"),
  JavaSpec.temurin("17"),
  JavaSpec.temurin("21")
)

ThisBuild / githubWorkflowBuildMatrixExclusions +=
  MatrixExclude(Map("java" -> "temurin@8", "os" -> "macos-latest"))

// Override generated upload/download steps to use broad target paths that work for all cross-build Scala versions
ThisBuild / githubWorkflowGeneratedUploadSteps := {
  val tar = WorkflowStep.Run(
    commands = List("tar cf targets.tar target project/target"),
    name = Some("Compress target directories")
  )
  val upload = WorkflowStep.Use(
    ref = sbtghactions.Action.upload,
    params = Map(
      "name" -> "target-$${{ matrix.os }}-$${{ matrix.scala }}-$${{ matrix.java }}",
      "path" -> "targets.tar"
    ),
    name = Some("Upload target directories")
  )
  Seq(tar, upload)
}

// Necessary to setup git so that sbt-scripted tests can run on github actions
ThisBuild / githubWorkflowBuildPreamble := Seq(
  WorkflowStep.Run(
    commands = List(
      "git config --global init.defaultBranch main",
      """git config --global user.email "sbt-pull-request-validator@github.com"""",
      """git config --global user.name "Sbt Pull Request Validator""""
    ),
    name = Some("Setup git")
  )
)

lazy val `sbt-pull-request-validator` = (project in file("."))
  .enablePlugins(SbtPlugin)
  .settings(
    name := "sbt-pull-request-validator",
    sbtPlugin := true,
    organization := "com.github.sbt",
    homepage := Some(url("https://github.com/sbt/sbt-pull-request-validator")),
    licenses := Seq("Apache-2.0" -> url("http://www.apache.org/licenses/LICENSE-2.0")),
    startYear := Some(2018),
    (pluginCrossBuild / sbtVersion) := {
      scalaBinaryVersion.value match {
        case "2.12" => "1.10.2"
        case _      => "2.0.0-RC12"
      }
    },
    libraryDependencies ++= {
      scalaBinaryVersion.value match {
        case "2.12" => Seq("com.github.sbt" % "sbt2-compat_2.12_1.0" % "0.1.0")
        case _      => Seq("com.github.sbt" % "sbt2-compat_sbt2_3" % "0.1.0")
      }
    },
    // https://mvnrepository.com/artifact/org.kohsuke/github-api
    libraryDependencies += "org.kohsuke" % "github-api" % "1.330",
    scriptedLaunchOpts ++= Seq(
      "-Dplugin.version=" + version.value
    ),
    Compile / scalacOptions ++= Def.uncached {
      scalaBinaryVersion.value match {
        case "2.12" =>
          Seq(
            "-unchecked",
            "-deprecation",
            "-Xlint",
            "-encoding",
            "UTF-8"
          ) ++ (
            if (insideCI.value) {
              Seq(
                "-opt-inline-from:<sources>",
                "-opt:l:inline"
              )
            } else Nil
          )
        case _ =>
          Seq(
            "-unchecked",
            "-deprecation",
            "-encoding",
            "UTF-8"
          )
      }
    }
  )
