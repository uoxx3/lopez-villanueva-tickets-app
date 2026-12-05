package lopez.villanueva.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
fun AppSkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
fun TicketListSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(4) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppSkeletonBlock(
                        Modifier
                            .fillMaxWidth(0.35f)
                            .height(14.dp)
                    )
                    AppSkeletonBlock(
                        Modifier
                            .fillMaxWidth(0.75f)
                            .height(20.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppSkeletonBlock(
                            Modifier
                                .weight(0.8f)
                                .height(32.dp), CircleShape
                        )
                        AppSkeletonBlock(
                            Modifier
                                .weight(0.6f)
                                .height(32.dp), CircleShape
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppSkeletonBlock(
            Modifier
                .fillMaxWidth(0.55f)
                .height(28.dp)
        )
        AppSkeletonBlock(
            Modifier
                .fillMaxWidth(0.8f)
                .height(18.dp)
        )
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppSkeletonBlock(
                                Modifier
                                    .fillMaxWidth(0.7f)
                                    .height(16.dp)
                            )
                            AppSkeletonBlock(
                                Modifier
                                    .fillMaxWidth(0.4f)
                                    .height(28.dp)
                            )
                        }
                    }
                }
            }
        }
        AppSkeletonBlock(
            Modifier
                .fillMaxWidth()
                .height(52.dp), RoundedCornerShape(14.dp)
        )
        repeat(3) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppSkeletonBlock(
                        Modifier
                            .fillMaxWidth(0.7f)
                            .height(18.dp)
                    )
                    AppSkeletonBlock(
                        Modifier
                            .fillMaxWidth(0.4f)
                            .height(14.dp)
                    )
                }
            }
        }
    }
}
