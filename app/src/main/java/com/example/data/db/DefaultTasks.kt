package com.example.data.db

import com.example.data.model.TaskCategory

object DefaultTasks {
    val all: List<TaskEntity> = listOf(
        TaskEntity(1, "Drink a full glass of water", TaskCategory.HYDRATION.name, "1 min", supportsPhotoProof = true, sortOrder = 1),
        TaskEntity(2, "Do 20 push-ups", TaskCategory.MOVEMENT.name, "20 reps", supportsPhotoProof = true, sortOrder = 2),
        TaskEntity(3, "Do 30 squats", TaskCategory.MOVEMENT.name, "30 reps", supportsPhotoProof = true, sortOrder = 3),
        TaskEntity(4, "Do 15 burpees", TaskCategory.MOVEMENT.name, "15 reps", supportsPhotoProof = true, sortOrder = 4),
        TaskEntity(5, "Hold a plank for 45 seconds", TaskCategory.MOVEMENT.name, "45 sec", supportsPhotoProof = true, sortOrder = 5),
        TaskEntity(6, "Stretch for 2 minutes", TaskCategory.MOVEMENT.name, "2 min", supportsPhotoProof = true, sortOrder = 6),
        TaskEntity(7, "Take 10 deep breaths", TaskCategory.MIND.name, "1 min", sortOrder = 7),
        TaskEntity(8, "Write 3 things you’re grateful for", TaskCategory.MIND.name, "2 min", requiresNote = true, sortOrder = 8),
        TaskEntity(9, "Meditate for 3 minutes", TaskCategory.MIND.name, "3 min", sortOrder = 9),
        TaskEntity(10, "Go outside and get sunlight for 2 minutes", TaskCategory.MIND.name, "2 min", supportsPhotoProof = true, sortOrder = 10),
        TaskEntity(11, "Tidy your desk/workspace for 3 minutes", TaskCategory.ROUTINE.name, "3 min", supportsPhotoProof = true, sortOrder = 11),
        TaskEntity(12, "Make your bed", TaskCategory.ROUTINE.name, "2 min", supportsPhotoProof = true, sortOrder = 12),
        TaskEntity(13, "Eat a piece of fruit", TaskCategory.HYDRATION.name, "2 min", supportsPhotoProof = true, sortOrder = 13),
        TaskEntity(14, "Do 40 jumping jacks", TaskCategory.MOVEMENT.name, "40 reps", supportsPhotoProof = true, sortOrder = 14),
        TaskEntity(15, "Walk around for 5 minutes", TaskCategory.MOVEMENT.name, "5 min", supportsPhotoProof = true, sortOrder = 15),
        TaskEntity(16, "Read 5 pages of a book", TaskCategory.LEARNING.name, "5 pages", supportsPhotoProof = true, sortOrder = 16),
        TaskEntity(17, "Write in a journal for 3 minutes", TaskCategory.MIND.name, "3 min", requiresNote = true, sortOrder = 17),
        TaskEntity(18, "Do 20 lunges (10 each leg)", TaskCategory.MOVEMENT.name, "20 reps", supportsPhotoProof = true, sortOrder = 18),
        TaskEntity(19, "Foam roll or stretch your back for 2 minutes", TaskCategory.MOVEMENT.name, "2 min", supportsPhotoProof = true, sortOrder = 19),
        TaskEntity(20, "Drink a second glass of water", TaskCategory.HYDRATION.name, "1 min", supportsPhotoProof = true, sortOrder = 20),
        TaskEntity(21, "Do 10 slow push-ups with perfect form", TaskCategory.MOVEMENT.name, "10 reps", supportsPhotoProof = true, sortOrder = 21),
        TaskEntity(22, "Practice good posture for 2 minutes", TaskCategory.ROUTINE.name, "2 min", sortOrder = 22),
        TaskEntity(23, "Text or call someone just to say hi", TaskCategory.SOCIAL.name, "2 min", sortOrder = 23),
        TaskEntity(24, "Clean one small area (sink, table, etc.)", TaskCategory.ROUTINE.name, "3 min", supportsPhotoProof = true, sortOrder = 24),
        TaskEntity(25, "Do 25 sit-ups or crunches", TaskCategory.MOVEMENT.name, "25 reps", supportsPhotoProof = true, sortOrder = 25),
        TaskEntity(26, "Listen to a motivational song while stretching", TaskCategory.MIND.name, "3 min", sortOrder = 26),
        TaskEntity(27, "Write down your top 3 priorities for the day", TaskCategory.ROUTINE.name, "2 min", requiresNote = true, sortOrder = 27),
        TaskEntity(28, "Do 1 minute of wall sits", TaskCategory.MOVEMENT.name, "1 min", supportsPhotoProof = true, sortOrder = 28),
        TaskEntity(29, "Splash cold water on your face", TaskCategory.HYDRATION.name, "30 sec", sortOrder = 29),
        TaskEntity(30, "Review yesterday’s wins (write 2 good things)", TaskCategory.MIND.name, "2 min", requiresNote = true, sortOrder = 30),
        TaskEntity(31, "Do 15 mountain climbers", TaskCategory.MOVEMENT.name, "15 reps", supportsPhotoProof = true, sortOrder = 31),
        TaskEntity(32, "Practice a language for 3 minutes", TaskCategory.LEARNING.name, "3 min", sortOrder = 32),
        TaskEntity(33, "Organize 5 items that are out of place", TaskCategory.ROUTINE.name, "2 min", supportsPhotoProof = true, sortOrder = 33),
        TaskEntity(34, "Do 20 calf raises", TaskCategory.MOVEMENT.name, "20 reps", supportsPhotoProof = true, sortOrder = 34),
        TaskEntity(35, "Sit in silence for 2 minutes with no phone", TaskCategory.MIND.name, "2 min", sortOrder = 35),
    )
}
