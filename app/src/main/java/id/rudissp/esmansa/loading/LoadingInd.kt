package id.rudissp.esmansa.loading

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import id.rudissp.esmansa.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingInd(modifier: Modifier = Modifier){
    LoadingIndicator(modifier = modifier)
}

@Preview(showBackground = true)
@Composable
private fun LoadingIndPreview() {
    AppTheme {
        LoadingInd()
    }
}
