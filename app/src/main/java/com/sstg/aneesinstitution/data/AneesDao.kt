package com.sstg.aneesinstitution.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AneesDao {
    // Students
    @Query("SELECT * FROM students ORDER BY name ASC")
    fun getAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE name LIKE '%' || :query || '%' OR studentClass LIKE '%' || :query || '%' OR school LIKE '%' || :query || '%' OR parentName LIKE '%' || :query || '%' OR parentPhone LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchStudents(query: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :studentId")
    suspend fun getStudentById(studentId: Long): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity): Long

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Delete
    suspend fun deleteStudent(student: StudentEntity)

    @Query("SELECT COUNT(*) FROM students")
    fun getStudentCount(): Flow<Int>

    // Subjects
    @Query("SELECT * FROM subjects")
    fun getAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE classLevel = :classLevel")
    fun getSubjectsForClass(classLevel: String): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Delete
    suspend fun deleteSubject(subject: SubjectEntity)

    // Lessons
    @Query("SELECT * FROM lessons WHERE subjectId = :subjectId")
    fun getLessonsForSubject(subjectId: Long): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons")
    suspend fun getAllLessonsList(): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity): Long

    @Delete
    suspend fun deleteLesson(lesson: LessonEntity)

    // Question Progress
    @Query("SELECT * FROM question_progress WHERE studentId = :studentId")
    fun getProgressForStudent(studentId: Long): Flow<List<QuestionProgressEntity>>

    @Query("SELECT * FROM question_progress WHERE studentId = :studentId AND lessonId = :lessonId")
    suspend fun getProgressForStudentAndLesson(studentId: Long, lessonId: Long): QuestionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProgress(progress: QuestionProgressEntity): Long

    // Attendance
    @Query("SELECT * FROM attendance WHERE date = :date")
    fun getAttendanceForDate(date: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId AND date LIKE :yearMonth || '%'")
    suspend fun getAttendanceForStudentMonth(studentId: Long, yearMonth: String): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAttendance(attendance: AttendanceEntity): Long

    @Query("SELECT COUNT(*) FROM attendance WHERE date = :date AND status = 'PRESENT'")
    fun getPresentCountForDate(date: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM attendance WHERE date = :date AND status = 'ABSENT'")
    fun getAbsentCountForDate(date: String): Flow<Int>

    // Daily Class Records
    @Query("SELECT * FROM daily_class_records ORDER BY date DESC")
    fun getAllDailyRecords(): Flow<List<DailyClassRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyRecord(record: DailyClassRecordEntity): Long
}
