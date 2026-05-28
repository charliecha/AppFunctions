package com.example.noteprovider

import androidx.appfunctions.AppFunctionContext
import androidx.appfunctions.AppFunctionFunctionNotFoundException
import androidx.appfunctions.service.`internal`.AppFunctionInvoker
import androidx.appfunctions.service.`internal`.ConfigurableAppFunctionFactory
import javax.`annotation`.processing.Generated
import kotlin.Any
import kotlin.String
import kotlin.collections.Map
import kotlin.collections.Set

@Generated("androidx.appfunctions.compiler.AppFunctionCompiler")
public class `$NoteAppFunctionService_AppFunctionInvoker` : AppFunctionInvoker {
  override val supportedFunctionIds: Set<String> = setOf(
    "com.example.noteprovider.NoteAppFunctionService#createNote",
    "com.example.noteprovider.NoteAppFunctionService#openNote",
  )

  override suspend fun unsafeInvoke(
    appFunctionContext: AppFunctionContext,
    functionIdentifier: String,
    parameters: Map<String, Any?>,
  ): Any? {
    val result: Any? = when (functionIdentifier) {
      "com.example.noteprovider.NoteAppFunctionService#createNote" -> {
        ConfigurableAppFunctionFactory<NoteAppFunctionService>(
          appFunctionContext.context
        ) { NoteAppFunctionService() }
        .createEnclosingClass(NoteAppFunctionService::class.java)
        .createNote(appFunctionContext, parameters["title"] as kotlin.String, parameters["content"] as kotlin.String?)
      }
      "com.example.noteprovider.NoteAppFunctionService#openNote" -> {
        ConfigurableAppFunctionFactory<NoteAppFunctionService>(
          appFunctionContext.context
        ) { NoteAppFunctionService() }
        .createEnclosingClass(NoteAppFunctionService::class.java)
        .openNote(appFunctionContext, parameters["noteId"] as kotlin.Long)
      }
      else -> {
        throw AppFunctionFunctionNotFoundException("Unable to find $functionIdentifier")
      }
    }
    return result
  }
}
