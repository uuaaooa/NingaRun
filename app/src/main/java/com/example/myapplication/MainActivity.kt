package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import android.util.Log

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    NinjaRun()
                }
            }
        }
    }
}

@Composable
fun NinjaRun() {
    // 게임 내부에서 사용할 기준 좌표 크기
    val worldWidth = 1000f
    val worldHeight = 1200f

    // 바닥과 캐릭터 크기
    val groundY = 950f
    val playerX = 160f
    val playerWidth = 75f
    val playerHeight = 100f

    // 장애물 크기
    val obstacleWidth = 65f
    val obstacleHeight = 85f

    // 게임 진행 정보
    var started by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    var hp by remember { mutableStateOf(3) }
    var score by remember { mutableStateOf(0) }
    var elapsed by remember { mutableStateOf(0f) }

    // 캐릭터 정보
    // playerY는 캐릭터의 위쪽 좌표
    var playerY by remember {
        mutableStateOf(groundY - playerHeight)
    }
    var velocityY by remember { mutableStateOf(0f) }
    var jumping by remember { mutableStateOf(false) }

    // 장애물 정보
    var obstacleX by remember { mutableStateOf(worldWidth) }

    // 충돌 후 남은 무적 시간
    var invincibleTime by remember { mutableStateOf(0f) }

    // 새 게임 시작 또는 재시작
    fun startGame() {
        hp = 3
        score = 0
        elapsed = 0f

        playerY = groundY - playerHeight
        velocityY = 0f
        jumping = false

        obstacleX = worldWidth
        invincibleTime = 0f

        paused = false
        finished = false
        started = true
    }

    // 화면을 터치했을 때 실행
    fun jump() {
        if (started && !paused && !finished && !jumping) {
            velocityY = -1100f
            jumping = true
        }
    }

    // 게임 진행 반복
    LaunchedEffect(started, paused, finished) {
        if (started && !paused && !finished) {
            Log.d(
                "GameLoop",
                "시작: 시간=$elapsed, 점수=$score, 장애물X=$obstacleX"
            )

            try {
                var previousTime = System.nanoTime()

                while (started && !paused && !finished) {
                    delay(16L)

                    val currentTime = System.nanoTime()

                    val deltaTime = (
                            (currentTime - previousTime) / 1_000_000_000f
                            ).coerceIn(0f, 0.05f)

                    previousTime = currentTime

                    // 시간과 점수
                    elapsed = (elapsed + deltaTime).coerceAtMost(60f)
                    score = elapsed.toInt() * 10

                    // 점프
                    if (jumping) {
                        velocityY += 2600f * deltaTime
                        playerY += velocityY * deltaTime

                        if (playerY + playerHeight >= groundY) {
                            playerY = groundY - playerHeight
                            velocityY = 0f
                            jumping = false
                        }
                    }

                    // 장애물 속도
                    val obstacleSpeed = when {
                        elapsed >= 40f -> 600f
                        elapsed >= 20f -> 500f
                        else -> 400f
                    }

                    // 장애물 이동
                    obstacleX -= obstacleSpeed * deltaTime

                    if (obstacleX + obstacleWidth < 0f) {
                        obstacleX = worldWidth + 250f
                    }

                    // 무적 시간
                    invincibleTime = (
                            invincibleTime - deltaTime
                            ).coerceAtLeast(0f)

                    // 충돌 판정
                    val obstacleY = groundY - obstacleHeight

                    val hit =
                        playerX < obstacleX + obstacleWidth &&
                                playerX + playerWidth > obstacleX &&
                                playerY < obstacleY + obstacleHeight &&
                                playerY + playerHeight > obstacleY

                    if (hit && invincibleTime <= 0f) {
                        hp -= 1
                        invincibleTime = 1f
                    }

                    // 게임 종료
                    if (hp <= 0 || elapsed >= 60f) {
                        finished = true
                    }
                }
            } finally {
                val reason = when {
                    finished -> "게임 종료"
                    paused -> "일시정지"
                    else -> "화면 구성에서 제거되거나 기타 종료"
                }

                Log.d(
                    "GameLoop",
                    "종료: 이유=$reason, 시간=$elapsed, " +
                            "점수=$score, 장애물X=$obstacleX"
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .background(Color(0xFFF3F5FA))
            .padding(16.dp)
    ) {
        // 상단 정보
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("점수: $score")
            Text("남은 시간: ${60 - elapsed.toInt()}초")
            Text("체력: $hp")
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 중앙 게임 영역
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFFDCEEFF))
                .pointerInput(started, paused, finished) {
                    detectTapGestures(
                        onTap = { jump() }
                    )
                }
        ) {
            // 기준 좌표를 실제 화면 크기에 맞춰 변환
            val scaleX = size.width / worldWidth
            val scaleY = size.height / worldHeight

            // 바닥
            drawRect(
                color = Color(0xFF50654D),
                topLeft = Offset(
                    x = 0f,
                    y = groundY * scaleY
                ),
                size = Size(
                    width = size.width,
                    height = (worldHeight - groundY) * scaleY
                )
            )

            // 닌자
            val playerColor =
                if (invincibleTime > 0f) {
                    Color.Blue.copy(alpha = 0.4f)
                } else {
                    Color.Blue
                }

            drawRect(
                color = playerColor,
                topLeft = Offset(
                    x = playerX * scaleX,
                    y = playerY * scaleY
                ),
                size = Size(
                    width = playerWidth * scaleX,
                    height = playerHeight * scaleY
                )
            )

            // 장애물
            drawRect(
                color = Color.Red,
                topLeft = Offset(
                    x = obstacleX * scaleX,
                    y = (groundY - obstacleHeight) * scaleY
                ),
                size = Size(
                    width = obstacleWidth * scaleX,
                    height = obstacleHeight * scaleY
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text("게임 영역을 터치하면 점프!")

        Button(
            onClick = { paused = !paused },
            enabled = started && !finished,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (paused) "계속하기" else "일시정지")
        }
    }

    // 시작 안내
    if (!started) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("닌자 점프 런") },
            text = {
                Text(
                    "화면을 터치해 장애물을 피하세요.\n" +
                            "체력 3개로 60초 동안 생존하면 성공합니다."
                )
            },
            confirmButton = {
                Button(onClick = { startGame() }) {
                    Text("시작")
                }
            }
        )
    }

    // 결과 표시
    if (finished) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    if (hp > 0) "임무 성공!" else "게임 오버"
                )
            },
            text = {
                Text("최종 점수: $score")
            },
            confirmButton = {
                Button(onClick = { startGame() }) {
                    Text("다시 시작")
                }
            }
        )
    }
}