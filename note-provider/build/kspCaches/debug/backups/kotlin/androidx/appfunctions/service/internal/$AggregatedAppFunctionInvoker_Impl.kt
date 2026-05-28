package androidx.appfunctions.service.`internal`

import com.example.noteprovider.`$NoteAppFunctionService_AppFunctionInvoker`
import javax.`annotation`.processing.Generated
import kotlin.collections.List

@Generated("androidx.appfunctions.compiler.AppFunctionCompiler")
public class `$AggregatedAppFunctionInvoker_Impl` : AggregatedAppFunctionInvoker() {
  override val invokers: List<AppFunctionInvoker> = listOf(
    `$NoteAppFunctionService_AppFunctionInvoker`(),
  )
}
