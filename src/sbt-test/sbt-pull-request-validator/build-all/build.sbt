lazy val a = project.in(file("a")).settings(commonSettings)

lazy val root = project.in(file(".")).settings(commonSettings).aggregate(a)

@transient val detectRun = taskKey[Unit]("")
@transient val detectRunAll = taskKey[Unit]("")
def commonSettings = Seq(
  detectRun := {
    val targetFile = (ThisProject / baseDirectory).value / "target" / "ran"
    IO.write(targetFile, "Test ran")
  },
  prValidatorTasks := Seq(detectRun),
  detectRunAll := {
    val targetFile = (ThisProject / baseDirectory).value / "target" / "ran-all"
    IO.write(targetFile, "Test ran")
  },
  prValidatorBuildAllTasks := Seq(detectRunAll)
)
ThisBuild / prValidatorTargetBranch := "targetBranch"
ThisBuild / prValidatorTravisNonPrEnforcedBuildAll := false
