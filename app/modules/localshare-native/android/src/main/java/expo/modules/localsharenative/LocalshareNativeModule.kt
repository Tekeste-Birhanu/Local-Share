package expo.modules.localsharenative

import android.os.Build
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class LocalshareNativeModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("LocalshareNative")

    Constant("androidApiLevel") {
      Build.VERSION.SDK_INT
    }

    Function("hello") {
      "LocalShare native module ready"
    }

    Events("onChange")

    AsyncFunction("setValueAsync") { value: String ->
      sendEvent("onChange", mapOf("value" to value))
    }
  }
}
