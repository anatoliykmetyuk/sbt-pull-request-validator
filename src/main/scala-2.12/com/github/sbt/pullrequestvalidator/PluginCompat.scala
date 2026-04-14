package com.github.sbt.pullrequestvalidator

import sbt.Keys._
import sbt._

private[pullrequestvalidator] object PrValidatorCompat {
  def defaultValidationTasks: Seq[TaskKey[_]] = Seq(Test / test)
}
