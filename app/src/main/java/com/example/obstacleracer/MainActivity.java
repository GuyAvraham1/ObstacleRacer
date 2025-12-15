package com.example.obstacleracer;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private ImageView player;
    private ImageView heart1, heart2, heart3;
    private TextView scoreText;
    private ConstraintLayout gameLayout;
    
    private List<ImageView> obstacles = new ArrayList<>();
    private Handler handler = new Handler();
    private Random random = new Random();
    private Vibrator vibrator;
    
    private int playerLane = 1; // 0 = left, 1 = middle, 2 = right
    private int lives = 3;
    private int score = 0;
    private boolean isGameRunning = false;
    
    // Speed settings - will increase during gameplay
    private static final int INITIAL_OBSTACLE_SPEED = 15;
    private static final int MAX_OBSTACLE_SPEED = 35;
    private static final int SPEED_INCREASE_INTERVAL = 5; // Increase speed every 5 points
    private int currentObstacleSpeed = INITIAL_OBSTACLE_SPEED;
    
    private static final int GAME_SPEED = 30;
    private static final long OBSTACLE_SPAWN_DELAY = 2000;
    
    private int screenHeight;
    private int laneWidth;
    private int leftLaneX;
    private int middleLaneX;
    private int rightLaneX;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initViews();
        initGame();
        startGame();
    }
    
    private void initViews() {
        player = findViewById(R.id.player);
        heart1 = findViewById(R.id.heart1);
        heart2 = findViewById(R.id.heart2);
        heart3 = findViewById(R.id.heart3);
        scoreText = findViewById(R.id.scoreText);
        gameLayout = findViewById(R.id.gameLayout);
        
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        
        ImageView leftButton = findViewById(R.id.leftButton);
        ImageView rightButton = findViewById(R.id.rightButton);
        View controlButtons = findViewById(R.id.controlButtons);
        
        leftButton.setOnClickListener(v -> moveLeft());
        rightButton.setOnClickListener(v -> moveRight());
        
        // Ensure control buttons stay on top of obstacles
        controlButtons.bringToFront();
        scoreText.bringToFront();
        findViewById(R.id.livesLayout).bringToFront();
    }
    
    private void initGame() {
        // Post to get actual dimensions after layout
        gameLayout.post(() -> {
            screenHeight = gameLayout.getHeight();
            laneWidth = gameLayout.getWidth() / 3;
            
            leftLaneX = laneWidth / 2 - player.getWidth() / 2;
            middleLaneX = laneWidth + laneWidth / 2 - player.getWidth() / 2;
            rightLaneX = 2 * laneWidth + laneWidth / 2 - player.getWidth() / 2;
            
            // Position player in middle lane at bottom
            player.setX(middleLaneX);
            player.setY(screenHeight - player.getHeight() - 200);
        });
    }
    
    private void startGame() {
        isGameRunning = true;
        handler.post(gameLoop);
        handler.postDelayed(obstacleSpawner, OBSTACLE_SPAWN_DELAY);
    }
    
    private void stopGame() {
        isGameRunning = false;
        handler.removeCallbacks(gameLoop);
        handler.removeCallbacks(obstacleSpawner);
    }
    
    private Runnable gameLoop = new Runnable() {
        @Override
        public void run() {
            if (isGameRunning) {
                updateObstacles();
                checkCollisions();
                handler.postDelayed(this, GAME_SPEED);
            }
        }
    };
    
    private Runnable obstacleSpawner = new Runnable() {
        @Override
        public void run() {
            if (isGameRunning) {
                spawnObstacle();
                handler.postDelayed(this, OBSTACLE_SPAWN_DELAY);
            }
        }
    };
    
    private void spawnObstacle() {
        ImageView obstacle = new ImageView(this);
        obstacle.setImageResource(R.drawable.obstacle);
        
        int randomLane = random.nextInt(3);
        int xPosition;
        
        switch (randomLane) {
            case 0:
                xPosition = leftLaneX;
                break;
            case 1:
                xPosition = middleLaneX;
                break;
            default:
                xPosition = rightLaneX;
                break;
        }
        
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                150, 150
        );
        obstacle.setLayoutParams(params);
        obstacle.setX(xPosition);
        obstacle.setY(-150);
        
        gameLayout.addView(obstacle);
        obstacles.add(obstacle);
    }
    
    private void updateObstacles() {
        List<ImageView> toRemove = new ArrayList<>();
        
        for (ImageView obstacle : obstacles) {
            obstacle.setY(obstacle.getY() + currentObstacleSpeed);
            
            // Remove obstacles that went off screen
            if (obstacle.getY() > screenHeight) {
                toRemove.add(obstacle);
                score++;
                updateScore();
                
                // Increase speed every SPEED_INCREASE_INTERVAL points
                if (score % SPEED_INCREASE_INTERVAL == 0 && currentObstacleSpeed < MAX_OBSTACLE_SPEED) {
                    currentObstacleSpeed += 2;
                    Toast.makeText(this, "Speed increased!", Toast.LENGTH_SHORT).show();
                }
            }
        }
        
        for (ImageView obstacle : toRemove) {
            gameLayout.removeView(obstacle);
            obstacles.remove(obstacle);
        }
    }
    
    private void checkCollisions() {
        for (ImageView obstacle : obstacles) {
            if (isColliding(player, obstacle)) {
                handleCollision(obstacle);
                break;
            }
        }
    }
    
    private boolean isColliding(ImageView view1, ImageView view2) {
        float v1Left = view1.getX();
        float v1Right = view1.getX() + view1.getWidth();
        float v1Top = view1.getY();
        float v1Bottom = view1.getY() + view1.getHeight();
        
        float v2Left = view2.getX();
        float v2Right = view2.getX() + view2.getWidth();
        float v2Top = view2.getY();
        float v2Bottom = view2.getY() + view2.getHeight();
        
        return v1Right > v2Left && v1Left < v2Right && 
               v1Bottom > v2Top && v1Top < v2Bottom;
    }
    
    private void handleCollision(ImageView obstacle) {
        // Remove the obstacle
        gameLayout.removeView(obstacle);
        obstacles.remove(obstacle);
        
        // Lose a life
        lives--;
        updateLives();
        
        // Show crash notification
        Toast.makeText(this, "Crash! " + lives + " lives remaining", Toast.LENGTH_SHORT).show();
        
        // Vibrate
        if (vibrator != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(500);
            }
        }
        
        // Check if game over
        if (lives <= 0) {
            gameOver();
        }
    }
    
    private void updateLives() {
        switch (lives) {
            case 2:
                heart3.setVisibility(View.INVISIBLE);
                break;
            case 1:
                heart2.setVisibility(View.INVISIBLE);
                break;
            case 0:
                heart1.setVisibility(View.INVISIBLE);
                break;
        }
    }
    
    private void updateScore() {
        scoreText.setText("Score: " + score);
    }
    
    private void gameOver() {
        // Stop the game completely
        stopGame();
        
        // Show game over dialog with score and play again button
        new AlertDialog.Builder(this)
                .setTitle("Game Over!")
                .setMessage("Your Score: " + score + "\n\nWould you like to play again?")
                .setCancelable(false)
                .setPositiveButton("Play Again", (dialog, which) -> {
                    resetGame();
                })
                .setNegativeButton("Exit", (dialog, which) -> {
                    finish();
                })
                .show();
    }
    
    private void resetGame() {
        // Clear obstacles
        for (ImageView obstacle : obstacles) {
            gameLayout.removeView(obstacle);
        }
        obstacles.clear();
        
        // Reset game state
        lives = 3;
        score = 0;
        playerLane = 1;
        currentObstacleSpeed = INITIAL_OBSTACLE_SPEED; // Reset speed to initial value
        
        // Reset UI
        heart1.setVisibility(View.VISIBLE);
        heart2.setVisibility(View.VISIBLE);
        heart3.setVisibility(View.VISIBLE);
        updateScore();
        
        // Reposition player
        player.setX(middleLaneX);
        
        // Start new game
        startGame();
    }
    
    private void moveLeft() {
        if (playerLane > 0) {
            playerLane--;
            updatePlayerPosition();
        }
    }
    
    private void moveRight() {
        if (playerLane < 2) {
            playerLane++;
            updatePlayerPosition();
        }
    }
    
    private void updatePlayerPosition() {
        float targetX;
        switch (playerLane) {
            case 0:
                targetX = leftLaneX;
                break;
            case 1:
                targetX = middleLaneX;
                break;
            default:
                targetX = rightLaneX;
                break;
        }
        
        player.animate()
                .x(targetX)
                .setDuration(200)
                .start();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopGame();
    }
}
