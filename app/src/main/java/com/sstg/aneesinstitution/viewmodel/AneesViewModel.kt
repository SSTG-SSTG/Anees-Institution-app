package com.sstg.aneesinstitution.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.sstg.aneesinstitution.data.DailyClassRecordEntity
import com.sstg.aneesinstitution.data.StudentEntity
import com.sstg.aneesinstitution.data.SubjectEntity
import com.sstg.aneesinstitution.data.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Task<T>.awaitTask(): T =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            continuation.resume(result)
        }
        addOnFailureListener { exception ->
            continuation.resumeWithException(exception)
        }
    }

class AneesViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.applicationContext.getSharedPreferences("anees_prefs", Context.MODE_PRIVATE)

    private fun getDeletedStudentIds(): MutableSet<String> {
        val strSet = prefs.getStringSet("deleted_student_ids", emptySet()) ?: emptySet()
        return strSet.toMutableSet()
    }

    private fun addDeletedStudentId(id: Long) {
        val set = getDeletedStudentIds()
        set.add(id.toString())
        prefs.edit().putStringSet("deleted_student_ids", set).commit()
    }

    private fun loadSavedStudents(): List<StudentEntity> {
        val jsonStr = prefs.getString("saved_students", null) ?: return emptyList()
        val deletedIds = getDeletedStudentIds()
        try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<StudentEntity>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.getLong("id")
                if (deletedIds.contains(id.toString())) continue

                val histObj = obj.optJSONObject("paymentHistory")
                val historyMap = mutableMapOf<String, String>()
                if (histObj != null) {
                    val keys = histObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        historyMap[k] = histObj.getString(k)
                    }
                }

                val recObj = obj.optJSONObject("receiptHistory")
                val receiptMap = mutableMapOf<String, String>()
                if (recObj != null) {
                    val keys = recObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        receiptMap[k] = recObj.getString(k)
                    }
                }

                list.add(
                    StudentEntity(
                        id = id,
                        name = obj.getString("name"),
                        studentClass = obj.getString("studentClass"),
                        school = obj.getString("school"),
                        parentName = obj.getString("parentName"),
                        parentPhone = obj.getString("parentPhone"),
                        joiningDate = obj.optString("joiningDate", "2026-09-27"),
                        gender = obj.optString("gender", "Male"),
                        medium = obj.optString("medium", "English Medium"),
                        board = obj.optString("board", "SB"),
                        groupName = obj.optString("groupName", "None"),
                        admissionDate = obj.optString("admissionDate", "2026-09-27"),
                        monthlyFee = obj.optDouble("monthlyFee", 500.0),
                        isFeePaid = obj.optBoolean("isFeePaid", false),
                        lastPaidMonth = obj.optString("lastPaidMonth", "2026-09"),
                        paymentHistory = historyMap,
                        receiptHistory = receiptMap,
                        notes = obj.optString("notes", "")
                    )
                )
            }
            return list
        } catch (_: Exception) {
            return emptyList()
        }
    }

    private fun saveStudentsToPrefs(list: List<StudentEntity>) {
        try {
            val deletedIds = getDeletedStudentIds()
            val jsonArray = JSONArray()
            for (s in list) {
                if (deletedIds.contains(s.id.toString())) continue
                val histObj = JSONObject()
                for ((k, v) in s.paymentHistory) {
                    histObj.put(k, v)
                }
                val recObj = JSONObject()
                for ((k, v) in s.receiptHistory) {
                    recObj.put(k, v)
                }
                val obj = JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("studentClass", s.studentClass)
                    put("school", s.school)
                    put("parentName", s.parentName)
                    put("parentPhone", s.parentPhone)
                    put("joiningDate", s.joiningDate)
                    put("gender", s.gender)
                    put("medium", s.medium)
                    put("board", s.board)
                    put("groupName", s.groupName)
                    put("admissionDate", s.admissionDate)
                    put("monthlyFee", s.monthlyFee)
                    put("isFeePaid", s.isFeePaid)
                    put("lastPaidMonth", s.lastPaidMonth)
                    put("paymentHistory", histObj)
                    put("receiptHistory", recObj)
                    put("notes", s.notes)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString("saved_students", jsonArray.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedUsers(): List<UserEntity> {
        val jsonStr = prefs.getString("saved_users_v2", null) ?: return emptyList()
        try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<UserEntity>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    UserEntity(
                        username = obj.getString("username"),
                        password = obj.getString("password"),
                        role = obj.optString("role", "staff")
                    )
                )
            }
            return list
        } catch (_: Exception) {
            return emptyList()
        }
    }

    private fun saveUsersToPrefs(list: List<UserEntity>) {
        try {
            val jsonArray = JSONArray()
            for (u in list) {
                val obj = JSONObject().apply {
                    put("username", u.username)
                    put("password", u.password)
                    put("role", u.role)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString("saved_users_v2", jsonArray.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedAttendance(): Map<String, Map<Long, String>> {
        val jsonStr = prefs.getString("saved_attendance", null) ?: return emptyMap()
        try {
            val jsonObj = JSONObject(jsonStr)
            val map = mutableMapOf<String, Map<Long, String>>()
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val normalizedDate = dateKey.replace("-", "/")
                val innerObj = jsonObj.getJSONObject(dateKey)
                val innerMap = mutableMapOf<Long, String>()
                val innerKeys = innerObj.keys()
                while (innerKeys.hasNext()) {
                    val studentIdStr = innerKeys.next()
                    val status = innerObj.getString(studentIdStr)
                    innerMap[studentIdStr.toLong()] = status
                }
                map[normalizedDate] = innerMap
            }
            return map
        } catch (_: Exception) {
            return emptyMap()
        }
    }

    private fun saveAttendanceToPrefs(history: Map<String, Map<Long, String>>) {
        try {
            val outerObj = JSONObject()
            for ((date, innerMap) in history) {
                val innerObj = JSONObject()
                for ((studentId, status) in innerMap) {
                    innerObj.put(studentId.toString(), status)
                }
                outerObj.put(date, innerObj)
            }
            prefs.edit().putString("saved_attendance", outerObj.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedLeaveReasons(): Map<String, String> {
        val jsonStr = prefs.getString("saved_leave_reasons", null) ?: return emptyMap()
        try {
            val jsonObj = JSONObject(jsonStr)
            val map = mutableMapOf<String, String>()
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = jsonObj.getString(k)
            }
            return map
        } catch (_: Exception) {
            return emptyMap()
        }
    }

    private fun saveLeaveReasonsToPrefs(reasons: Map<String, String>) {
        try {
            val obj = JSONObject()
            for ((k, v) in reasons) {
                obj.put(k, v)
            }
            prefs.edit().putString("saved_leave_reasons", obj.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedSubjects(): List<SubjectEntity> {
        val jsonStr = prefs.getString("saved_subjects_v7", null) ?: return emptyList()
        try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<SubjectEntity>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    SubjectEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        classLevel = obj.getString("classLevel"),
                        board = obj.optString("board", "SB"),
                        groupName = obj.optString("groupName", "General")
                    )
                )
            }
            return list
        } catch (_: Exception) {
            return emptyList()
        }
    }

    private fun saveSubjectsToPrefs(list: List<SubjectEntity>) {
        try {
            val jsonArray = JSONArray()
            for (s in list) {
                val obj = JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("classLevel", s.classLevel)
                    put("board", s.board)
                    put("groupName", s.groupName)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString("saved_subjects_v7", jsonArray.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedClassFees(): Map<String, Double> {
        val jsonStr = prefs.getString("saved_class_fees", null) ?: return emptyMap()
        try {
            val jsonObj = JSONObject(jsonStr)
            val map = mutableMapOf<String, Double>()
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = jsonObj.getDouble(k)
            }
            return map
        } catch (_: Exception) {
            return emptyMap()
        }
    }

    private fun saveClassFeesToPrefs(fees: Map<String, Double>) {
        try {
            val jsonObj = JSONObject()
            for ((k, v) in fees) {
                jsonObj.put(k, v)
            }
            prefs.edit().putString("saved_class_fees", jsonObj.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedCustomGroups(): Map<String, List<String>> {
        val jsonStr = prefs.getString("saved_custom_groups", null) ?: return emptyMap()
        try {
            val jsonObj = JSONObject(jsonStr)
            val map = mutableMapOf<String, List<String>>()
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val jsonArr = jsonObj.getJSONArray(k)
                val list = mutableListOf<String>()
                for (i in 0 until jsonArr.length()) {
                    list.add(jsonArr.getString(i))
                }
                map[k] = list
            }
            return map
        } catch (_: Exception) {
            return emptyMap()
        }
    }

    private fun saveCustomGroupsToPrefs(map: Map<String, List<String>>) {
        try {
            val jsonObj = JSONObject()
            for ((k, list) in map) {
                val jsonArr = JSONArray()
                for (item in list) {
                    jsonArr.put(item)
                }
                jsonObj.put(k, jsonArr)
            }
            prefs.edit().putString("saved_custom_groups", jsonObj.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedCustomLessons(): Map<Long, List<String>> {
        val jsonStr = prefs.getString("saved_custom_lessons", null) ?: return emptyMap()
        try {
            val jsonObj = JSONObject(jsonStr)
            val map = mutableMapOf<Long, List<String>>()
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val jsonArr = jsonObj.getJSONArray(k)
                val list = mutableListOf<String>()
                for (i in 0 until jsonArr.length()) {
                    list.add(jsonArr.getString(i))
                }
                map[k.toLong()] = list
            }
            return map
        } catch (_: Exception) {
            return emptyMap()
        }
    }

    private fun saveCustomLessonsToPrefs(map: Map<Long, List<String>>) {
        try {
            val jsonObj = JSONObject()
            for ((k, list) in map) {
                val jsonArr = JSONArray()
                for (item in list) {
                    jsonArr.put(item)
                }
                jsonObj.put(k.toString(), jsonArr)
            }
            prefs.edit().putString("saved_custom_lessons", jsonObj.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedCustomQuestions(): Map<String, List<String>> {
        val jsonStr = prefs.getString("saved_custom_questions", null) ?: return emptyMap()
        try {
            val jsonObj = JSONObject(jsonStr)
            val map = mutableMapOf<String, List<String>>()
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val jsonArr = jsonObj.getJSONArray(k)
                val list = mutableListOf<String>()
                for (i in 0 until jsonArr.length()) {
                    list.add(jsonArr.getString(i))
                }
                map[k] = list
            }
            return map
        } catch (_: Exception) {
            return emptyMap()
        }
    }

    private fun saveCustomQuestionsToPrefs(map: Map<String, List<String>>) {
        try {
            val jsonObj = JSONObject()
            for ((k, list) in map) {
                val jsonArr = JSONArray()
                for (item in list) {
                    jsonArr.put(item)
                }
                jsonObj.put(k, jsonArr)
            }
            prefs.edit().putString("saved_custom_questions", jsonObj.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadSavedQuestionProgress(): Map<String, Boolean> {
        val jsonStr = prefs.getString("saved_question_progress_v2", null) ?: return emptyMap()
        try {
            val jsonObj = JSONObject(jsonStr)
            val map = mutableMapOf<String, Boolean>()
            val keys = jsonObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = jsonObj.getBoolean(k)
            }
            return map
        } catch (_: Exception) {
            return emptyMap()
        }
    }

    private fun saveQuestionProgressToPrefs(prog: Map<String, Boolean>) {
        try {
            val jsonObj = JSONObject()
            for ((k, v) in prog) {
                jsonObj.put(k, v)
            }
            prefs.edit().putString("saved_question_progress_v2", jsonObj.toString()).commit()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // StateFlow Property Declarations
    private val _students = MutableStateFlow(loadSavedStudents())
    val students: StateFlow<List<StudentEntity>> = _students.asStateFlow()

    private val _attendanceHistory = MutableStateFlow(loadSavedAttendance())
    val attendanceHistory: StateFlow<Map<String, Map<Long, String>>> = _attendanceHistory.asStateFlow()

    private val _leaveReasons = MutableStateFlow(loadSavedLeaveReasons())
    val leaveReasons: StateFlow<Map<String, String>> = _leaveReasons.asStateFlow()

    private val _subjects = MutableStateFlow(loadSavedSubjects())
    val subjects: StateFlow<List<SubjectEntity>> = _subjects.asStateFlow()

    private val _users = MutableStateFlow(loadSavedUsers())
    val users: StateFlow<List<UserEntity>> = _users.asStateFlow()

    private val _currentUserRole = MutableStateFlow(prefs.getString("logged_in_role", "owner") ?: "owner")
    val currentUserRole: StateFlow<String> = _currentUserRole.asStateFlow()

    private val _classFees = MutableStateFlow(loadSavedClassFees())
    val classFees: StateFlow<Map<String, Double>> = _classFees.asStateFlow()

    private val _cbseFeeIncrement = MutableStateFlow(prefs.getFloat("cbse_fee_increment", 200f).toDouble())
    val cbseFeeIncrement: StateFlow<Double> = _cbseFeeIncrement.asStateFlow()

    private val _customGroups = MutableStateFlow(loadSavedCustomGroups())
    val customGroups: StateFlow<Map<String, List<String>>> = _customGroups.asStateFlow()

    private val _customLessons = MutableStateFlow(loadSavedCustomLessons())
    val customLessons: StateFlow<Map<Long, List<String>>> = _customLessons.asStateFlow()

    private val _customQuestions = MutableStateFlow(loadSavedCustomQuestions())
    val customQuestions: StateFlow<Map<String, List<String>>> = _customQuestions.asStateFlow()

    private val _questionProgress = MutableStateFlow(loadSavedQuestionProgress())
    val questionProgress: StateFlow<Map<String, Boolean>> = _questionProgress.asStateFlow()

    private val _dailyRecords = MutableStateFlow(
        listOf(
            DailyClassRecordEntity(1L, "2026-09-25", "Tamil: Lesson 3 Completed, Mathematics: Exercise 4.2 Completed", "Tamil Lesson 3 – 3 Mark Questions")
        )
    )
    val dailyRecords: StateFlow<List<DailyClassRecordEntity>> = _dailyRecords.asStateFlow()

    val studentCount: StateFlow<Int> = students.map { it.size }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        _students.value.size
    )

    private val db = FirebaseFirestore.getInstance()

    init {
        try {
            db.enableNetwork()
        } catch (_: Exception) {}
        fetchAllCloudData()
        pushSettingsToFirestore()
        fetchUsers()
    }

    fun fetchUsers() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = mutableListOf<UserEntity>()
            try {
                val snap = db.collection("users").get().awaitTask()
                for (doc in snap.documents) {
                    val u = doc.getString("username") ?: doc.id
                    val p = doc.getString("password") ?: ""
                    val r = doc.getString("role") ?: "staff"
                    if (u.isNotBlank()) {
                        list.add(UserEntity(u, p, r))
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching users", e)
            }

            // Fallback to local users if cloud is empty
            if (list.isEmpty()) {
                list.addAll(_users.value)
            }

            val uniqueList = list.distinctBy { it.username.lowercase().trim() }

            withContext(Dispatchers.Main) {
                _users.value = uniqueList
                saveUsersToPrefs(uniqueList)
            }
        }
    }

    fun saveUser(username: String, password: String, role: String, onResult: (Boolean, String) -> Unit) {
        _users.update { current ->
            val updated = current.filter { !it.username.equals(username, true) } + UserEntity(username, password, role)
            saveUsersToPrefs(updated)
            updated
        }
        onResult(true, "User '$username' saved successfully!")

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val userMap = hashMapOf(
                    "username" to username,
                    "password" to password,
                    "role" to role
                )
                db.collection("users").document(username).set(userMap).awaitTask()
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error saving user", e)
            }
        }
    }

    fun deleteUser(username: String, onResult: (Boolean, String) -> Unit) {
        _users.update { current ->
            val updated = current.filter { !it.username.equals(username, true) }
            saveUsersToPrefs(updated)
            updated
        }
        onResult(true, "User '$username' deleted successfully!")

        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.collection("users").document(username).delete().awaitTask()
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error deleting user", e)
            }
        }
    }

    private fun getSubjectDocKey(board: String, classLevel: String, groupName: String, subjectName: String): String {
        return "${board}_${classLevel.replace(" ", "_")}_${groupName.replace(" ", "_")}_${subjectName.replace(" ", "_")}"
    }

    fun fetchAllCloudData() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. Fetch Students with ultra-robust field extraction & deletion filtering
                val studentSnap = db.collection("students").get().awaitTask()
                val deletedIds = getDeletedStudentIds()
                val list = mutableListOf<StudentEntity>()
                var i = 0L
                for (doc in studentSnap.documents) {
                    i++
                    val rawId = (doc.get("id") as? Number)?.toLong() 
                        ?: doc.getString("id")?.toLongOrNull() 
                        ?: doc.id.toLongOrNull() 
                        ?: i

                    if (deletedIds.contains(rawId.toString()) || deletedIds.contains(doc.id)) {
                        continue // Skip locally deleted student so it never gets resurrected!
                    }

                    @Suppress("UNCHECKED_CAST")
                    val histMap = (doc.get("payment_history") as? Map<String, String>) 
                        ?: (doc.get("paymentHistory") as? Map<String, String>) 
                        ?: emptyMap()

                    @Suppress("UNCHECKED_CAST")
                    val recMap = (doc.get("receipt_history") as? Map<String, String>)
                        ?: (doc.get("receiptHistory") as? Map<String, String>)
                        ?: emptyMap()

                    val nameVal = doc.getString("name") ?: ""
                    val studentClassVal = doc.getString("student_class") ?: doc.getString("studentClass") ?: "10th Standard"
                    val schoolVal = doc.getString("school") ?: ""
                    val parentNameVal = doc.getString("parent_name") ?: doc.getString("parentName") ?: ""
                    val parentPhoneVal = doc.getString("parent_phone") ?: doc.getString("parentPhone") ?: ""
                    val joiningDateVal = doc.getString("joining_date") ?: doc.getString("joiningDate") ?: "2026-09-27"
                    val genderVal = doc.getString("gender") ?: "Male"
                    val mediumVal = doc.getString("medium") ?: "English Medium"
                    val boardVal = doc.getString("board") ?: "SB"
                    val groupNameVal = doc.getString("group_name") ?: doc.getString("groupName") ?: "None"
                    val admissionDateVal = doc.getString("admission_date") ?: doc.getString("admissionDate") ?: "2026-09-27"

                    val feeVal = (doc.get("monthly_fee") as? Number)?.toDouble()
                        ?: (doc.get("monthlyFee") as? Number)?.toDouble()
                        ?: 500.0

                    val rawPaid = doc.get("is_fee_paid") ?: doc.get("isFeePaid")
                    val isPaidVal = when (rawPaid) {
                        is Boolean -> rawPaid
                        is Number -> rawPaid.toLong() == 1L
                        is String -> rawPaid.equals("true", true) || rawPaid == "1"
                        else -> false
                    }

                    val lastPaidVal = doc.getString("last_paid_month") ?: doc.getString("lastPaidMonth") ?: "2026-09"
                    val notesVal = doc.getString("notes") ?: ""

                    list.add(
                        StudentEntity(
                            id = rawId,
                            name = nameVal,
                            studentClass = studentClassVal,
                            school = schoolVal,
                            parentName = parentNameVal,
                            parentPhone = parentPhoneVal,
                            joiningDate = joiningDateVal,
                            gender = genderVal,
                            medium = mediumVal,
                            board = boardVal,
                            groupName = groupNameVal,
                            admissionDate = admissionDateVal,
                            monthlyFee = feeVal,
                            isFeePaid = isPaidVal,
                            lastPaidMonth = lastPaidVal,
                            paymentHistory = histMap,
                            receiptHistory = recMap,
                            notes = notesVal
                        )
                    )
                }
                val localStudents = _students.value
                val mergedStudents = (localStudents + list)
                    .groupBy { it.id }
                    .map { (id, studentList) ->
                        if (studentList.size == 1) {
                            studentList[0]
                        } else {
                            val local = studentList.find { it in localStudents } ?: studentList[0]
                            val cloud = studentList.find { it in list } ?: studentList[0]

                            val combinedHistory = cloud.paymentHistory + local.paymentHistory
                            val combinedReceipts = cloud.receiptHistory + local.receiptHistory
                            val latestPaidMonth = (combinedHistory.keys + listOf(cloud.lastPaidMonth, local.lastPaidMonth))
                                .filter { it.isNotBlank() }
                                .maxOrNull() ?: cloud.lastPaidMonth

                            cloud.copy(
                                isFeePaid = cloud.isFeePaid || local.isFeePaid,
                                lastPaidMonth = latestPaidMonth,
                                paymentHistory = combinedHistory,
                                receiptHistory = combinedReceipts
                            )
                        }
                    }
                withContext(Dispatchers.Main) {
                    _students.value = mergedStudents
                    saveStudentsToPrefs(mergedStudents)
                }
                syncAllStudentsToServer { _, _ -> }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching students", e)
            }

            try {
                // 2. Fetch Attendance
                val attSnap = db.collection("attendance").get().awaitTask()
                val attMap = mutableMapOf<String, Map<Long, String>>()
                for (doc in attSnap.documents) {
                    val dateKey = doc.id.replace("-", "/")
                    val data = doc.data
                    if (data != null) {
                        val innerMap = mutableMapOf<Long, String>()
                        for ((k, v) in data) {
                            k.toLongOrNull()?.let { studentId ->
                                if (v is String) innerMap[studentId] = v
                            }
                        }
                        attMap[dateKey] = innerMap
                    }
                }
                if (attMap.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _attendanceHistory.value = attMap
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching attendance", e)
            }

            try {
                // 3. Fetch Subjects
                val subjSnap = db.collection("subjects").get().awaitTask()
                val subjList = mutableListOf<SubjectEntity>()
                val lessonsMap = mutableMapOf<Long, List<String>>()
                var sId = 1L
                for (doc in subjSnap.documents) {
                    sId++
                    val id = (doc.get("id") as? Number)?.toLong() ?: doc.id.toLongOrNull() ?: sId
                    val name = doc.getString("name") ?: ""
                    val classLevel = doc.getString("class_level") ?: doc.getString("classLevel") ?: "10th Standard"
                    val board = doc.getString("board") ?: "SB"
                    val groupName = doc.getString("group_name") ?: doc.getString("groupName") ?: "General"

                    val subjEntity = SubjectEntity(
                        id = id,
                        name = name,
                        classLevel = classLevel,
                        board = board,
                        groupName = groupName
                    )

                    if (subjList.none { it.name.equals(name, true) && it.classLevel.equals(classLevel, true) && it.board.equals(board, true) && it.groupName.equals(groupName, true) }) {
                        subjList.add(subjEntity)
                    }

                    @Suppress("UNCHECKED_CAST")
                    val lessonList = doc.get("lessons") as? List<String>
                    if (lessonList != null) {
                        lessonsMap[id] = lessonList
                    }
                }
                if (subjList.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _subjects.value = subjList
                        if (lessonsMap.isNotEmpty()) {
                            _customLessons.update { current ->
                                val updated = current.toMutableMap()
                                updated.putAll(lessonsMap)
                                updated
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching subjects", e)
            }

            try {
                // 4. Fetch Custom Groups
                val groupsSnap = db.collection("custom_groups").get().awaitTask()
                val groupsMap = mutableMapOf<String, List<String>>()
                for (doc in groupsSnap.documents) {
                    val key = doc.id
                    @Suppress("UNCHECKED_CAST")
                    val items = doc.get("groups") as? List<String>
                    if (items != null) {
                        groupsMap[key] = items
                    }
                }
                if (groupsMap.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _customGroups.value = groupsMap
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching custom groups", e)
            }

            try {
                // 5. Fetch Custom Questions
                val qSnap = db.collection("custom_questions").get().awaitTask()
                val qMap = mutableMapOf<String, List<String>>()
                for (doc in qSnap.documents) {
                    val key = doc.id
                    @Suppress("UNCHECKED_CAST")
                    val items = doc.get("questions") as? List<String>
                    if (items != null) {
                        qMap[key] = items
                    }
                }
                if (qMap.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _customQuestions.value = qMap
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching custom questions", e)
            }

            try {
                // 6. Fetch Question Progress
                val progSnap = db.collection("question_progress").get().awaitTask()
                val progMap = mutableMapOf<String, Boolean>()
                for (doc in progSnap.documents) {
                    val key = doc.id
                    val done = doc.getBoolean("completed") ?: false
                    progMap[key] = done
                }
                if (progMap.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _questionProgress.value = progMap
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching question progress", e)
            }

            try {
                // 7. Fetch Class Fees & CBSE Increment
                val settingsDoc = db.collection("settings").document("fees").get().awaitTask()
                if (settingsDoc.exists()) {
                    val cbseInc = settingsDoc.getDouble("cbse_increment")
                    if (cbseInc != null) {
                        _cbseFeeIncrement.value = cbseInc
                        prefs.edit().putFloat("cbse_fee_increment", cbseInc.toFloat()).apply()
                    }
                    val rawFees = settingsDoc.get("class_fees") as? Map<*, *>
                    if (rawFees != null) {
                        val feesMap = mutableMapOf<String, Double>()
                        for ((k, v) in rawFees) {
                            if (k is String && v is Number) {
                                feesMap[k] = v.toDouble()
                            }
                        }
                        if (feesMap.isNotEmpty()) {
                            _classFees.value = feesMap
                            saveClassFeesToPrefs(feesMap)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error fetching settings", e)
            }
        }
    }

    fun login(username: String, pinOrPass: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                var matched = false
                var role = "staff"

                // 1. Check Firestore server
                try {
                    val snapshot = db.collection("users").whereEqualTo("username", username).get(Source.SERVER).awaitTask()
                    if (snapshot.documents.isNotEmpty()) {
                        val userDoc = snapshot.documents[0]
                        val dbPass = userDoc.getString("password") ?: ""
                        role = userDoc.getString("role") ?: "staff"
                        if (dbPass == pinOrPass) {
                            matched = true
                        }
                    }
                } catch (e: Exception) {
                    Log.e("FIRESTORE", "Server login query error", e)
                }

                // 2. Fallback check for locally saved users only (NO hardcoded default accounts)
                if (!matched) {
                    val localUser = _users.value.find { it.username.equals(username, true) }
                    if (localUser != null && localUser.password == pinOrPass) {
                        matched = true
                        role = localUser.role
                    }
                }

                if (matched) {
                    prefs.edit().putBoolean("is_logged_in", true).putString("logged_in_role", role).commit()
                    _currentUserRole.value = role
                    fetchAllCloudData()
                    withContext(Dispatchers.Main) {
                        onResult(true, role)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onResult(false, "Invalid username or password")
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Login error", e)
                withContext(Dispatchers.Main) {
                    onResult(false, "Login failed. Please check your internet connection.")
                }
            }
        }
    }

    fun isLoggedIn(): Boolean {
        val loggedIn = prefs.getBoolean("is_logged_in", false)
        Log.d("LOGIN_DEBUG", "isLoggedIn() checked: $loggedIn")
        return loggedIn
    }

    fun logout() {
        prefs.edit().putBoolean("is_logged_in", false).remove("logged_in_role").commit()
        _currentUserRole.value = "owner"
    }

    fun getClassFee(className: String, board: String = "SB"): Double {
        val baseFee = _classFees.value[className] ?: 500.0
        return if (board.equals("CBSE", ignoreCase = true)) {
            baseFee + _cbseFeeIncrement.value
        } else {
            baseFee
        }
    }

    private fun pushSettingsToFirestore(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val settingsMap = hashMapOf(
                    "cbse_increment" to _cbseFeeIncrement.value,
                    "class_fees" to _classFees.value
                )
                db.collection("settings").document("fees").set(settingsMap).awaitTask()
                Log.d("FIRESTORE", "Settings successfully saved to Firestore: $settingsMap")
                withContext(Dispatchers.Main) {
                    onResult?.invoke(true, "")
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error pushing settings", e)
                withContext(Dispatchers.Main) {
                    onResult?.invoke(false, e.message ?: "Failed to push settings to cloud")
                }
            }
        }
    }

    fun setClassFee(className: String, amount: Double, onResult: ((Boolean, String) -> Unit)? = null) {
        _classFees.update { current ->
            val updated = current.toMutableMap()
            updated[className] = amount
            saveClassFeesToPrefs(updated)
            updated
        }
        updateStudentsMonthlyFeeForClass(className)
        pushSettingsToFirestore(onResult)
    }

    fun setCbseFeeIncrement(amount: Double, onResult: ((Boolean, String) -> Unit)? = null) {
        _cbseFeeIncrement.value = amount
        prefs.edit().putFloat("cbse_fee_increment", amount.toFloat()).commit()
        updateAllStudentsMonthlyFees()
        pushSettingsToFirestore(onResult)
    }

    private fun updateStudentsMonthlyFeeForClass(className: String) {
        _students.update { currentList ->
            val updatedList = currentList.map { student ->
                if (student.studentClass.equals(className, ignoreCase = true)) {
                    val newFee = getClassFee(student.studentClass, student.board)
                    val updatedStudent = student.copy(monthlyFee = newFee)
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            val studentMap = hashMapOf<String, Any>(
                                "id" to updatedStudent.id,
                                "name" to updatedStudent.name,
                                "student_class" to updatedStudent.studentClass,
                                "school" to updatedStudent.school,
                                "parent_name" to updatedStudent.parentName,
                                "parent_phone" to updatedStudent.parentPhone,
                                "joining_date" to updatedStudent.joiningDate,
                                "gender" to updatedStudent.gender,
                                "medium" to updatedStudent.medium,
                                "board" to updatedStudent.board,
                                "group_name" to updatedStudent.groupName,
                                "admission_date" to updatedStudent.admissionDate,
                                "monthly_fee" to updatedStudent.monthlyFee,
                                "is_fee_paid" to if (updatedStudent.isFeePaid) 1 else 0,
                                "last_paid_month" to updatedStudent.lastPaidMonth,
                                "payment_history" to updatedStudent.paymentHistory,
                                "receipt_history" to updatedStudent.receiptHistory
                            )
                            db.collection("students").document(updatedStudent.id.toString()).set(studentMap).awaitTask()
                            Log.d("FIRESTORE", "Updated monthly fee for student ${updatedStudent.id}: $newFee")
                        } catch (e: Exception) {
                            Log.e("FIRESTORE", "Error updating student monthly fee", e)
                        }
                    }
                    updatedStudent
                } else {
                    student
                }
            }
            saveStudentsToPrefs(updatedList)
            updatedList
        }
    }

    private fun updateAllStudentsMonthlyFees() {
        _students.update { currentList ->
            val updatedList = currentList.map { student ->
                val newFee = getClassFee(student.studentClass, student.board)
                val updatedStudent = student.copy(monthlyFee = newFee)
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val studentMap = hashMapOf<String, Any>(
                            "id" to updatedStudent.id,
                            "name" to updatedStudent.name,
                            "student_class" to updatedStudent.studentClass,
                            "school" to updatedStudent.school,
                            "parent_name" to updatedStudent.parentName,
                            "parent_phone" to updatedStudent.parentPhone,
                            "joining_date" to updatedStudent.joiningDate,
                            "gender" to updatedStudent.gender,
                            "medium" to updatedStudent.medium,
                            "board" to updatedStudent.board,
                            "group_name" to updatedStudent.groupName,
                            "admission_date" to updatedStudent.admissionDate,
                            "monthly_fee" to updatedStudent.monthlyFee,
                            "is_fee_paid" to if (updatedStudent.isFeePaid) 1 else 0,
                            "last_paid_month" to updatedStudent.lastPaidMonth,
                            "payment_history" to updatedStudent.paymentHistory,
                            "receipt_history" to updatedStudent.receiptHistory
                        )
                        db.collection("students").document(updatedStudent.id.toString()).set(studentMap).awaitTask()
                        Log.d("FIRESTORE", "Updated monthly fee for student ${updatedStudent.id}: $newFee")
                    } catch (e: Exception) {
                        Log.e("FIRESTORE", "Error updating student monthly fee", e)
                    }
                }
                updatedStudent
            }
            saveStudentsToPrefs(updatedList)
            updatedList
        }
    }

    fun getCustomGroups(board: String, classLevel: String): List<String> {
        val key = "${board}_${classLevel.replace(" ", "_")}"
        val explicitGroups = _customGroups.value[key] ?: emptyList()
        val subjectGroups = subjects.value
            .filter { it.classLevel.equals(classLevel, ignoreCase = true) && it.board.equals(board, ignoreCase = true) }
            .map { it.groupName }
            .distinct()
            .filter { it.isNotBlank() && !it.equals("General", true) && !it.equals("None", true) }
        return (explicitGroups + subjectGroups).distinct()
    }

    fun addCustomGroup(board: String, classLevel: String, groupName: String) {
        val key = "${board}_${classLevel.replace(" ", "_")}"
        _customGroups.update { current ->
            val updated = current.toMutableMap()
            val list = (updated[key] ?: emptyList()).toMutableList()
            if (!list.contains(groupName)) {
                list.add(groupName)
            }
            updated[key] = list
            saveCustomGroupsToPrefs(updated)
            pushCustomGroupsToFirestore(key, list)
            updated
        }
    }

    private fun pushCustomGroupsToFirestore(key: String, list: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val board = key.split("_")[0]
                val classLevel = key.substringAfter("_").replace("_", " ")
                val groupSubjectsMap = mutableMapOf<String, List<String>>()
                for (gName in list) {
                    val subs = subjects.value
                        .filter { it.board.equals(board, true) && it.classLevel.equals(classLevel, true) && it.groupName.equals(gName, true) }
                        .map { it.name }
                    groupSubjectsMap[gName] = subs
                }
                db.collection("custom_groups").document(key).set(
                    hashMapOf(
                        "groups" to list,
                        "group_subjects" to groupSubjectsMap
                    )
                )
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error pushing custom groups & subdivisions", e)
            }
        }
    }

    fun deleteCustomGroup(board: String, classLevel: String, groupName: String) {
        val key = "${board}_${classLevel.replace(" ", "_")}"
        _customGroups.update { current ->
            val updated = current.toMutableMap()
            val list = (updated[key] ?: emptyList()).toMutableList()
            list.remove(groupName)
            updated[key] = list
            saveCustomGroupsToPrefs(updated)
            pushCustomGroupsToFirestore(key, list)
            updated
        }

        // Also remove any subjects associated with this group
        val subjectsToDelete = subjects.value.filter {
            it.board.equals(board, ignoreCase = true) &&
            it.classLevel.equals(classLevel, ignoreCase = true) &&
            it.groupName.equals(groupName, ignoreCase = true)
        }
        for (subj in subjectsToDelete) {
            deleteSubject(subj)
        }
    }

    fun getCustomLessons(subjectId: Long): List<String> {
        return _customLessons.value[subjectId] ?: emptyList()
    }

    private fun pushCustomLessonsToFirestore(subjectId: Long, list: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val subject = subjects.value.find { it.id == subjectId }
                val docKey = if (subject != null) {
                    getSubjectDocKey(subject.board, subject.classLevel, subject.groupName, subject.name)
                } else {
                    subjectId.toString()
                }

                if (list.isEmpty()) {
                    db.collection("custom_lessons").document(docKey).delete()
                    db.collection("custom_lessons").document(subjectId.toString()).delete()
                } else {
                    val lessonData = hashMapOf("lessons" to list, "subject_name" to (subject?.name ?: ""))
                    db.collection("custom_lessons").document(docKey).set(lessonData)
                    db.collection("custom_lessons").document(subjectId.toString()).set(lessonData)

                    // Also update the main subject document with lessons array
                    if (subject != null) {
                        db.collection("subjects").document(docKey).update("lessons", list)
                    }
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error pushing custom lessons", e)
            }
        }
    }

    fun addCustomLesson(subjectId: Long, lessonName: String) {
        _customLessons.update { current ->
            val updated = current.toMutableMap()
            val list = (updated[subjectId] ?: emptyList()).toMutableList()
            if (!list.contains(lessonName)) {
                list.add(lessonName)
            }
            updated[subjectId] = list
            saveCustomLessonsToPrefs(updated)
            pushCustomLessonsToFirestore(subjectId, list)
            updated
        }
    }

    fun deleteCustomLesson(subjectId: Long, lessonName: String) {
        _customLessons.update { current ->
            val updated = current.toMutableMap()
            val list = (updated[subjectId] ?: emptyList()).toMutableList()
            list.remove(lessonName)
            updated[subjectId] = list
            saveCustomLessonsToPrefs(updated)
            pushCustomLessonsToFirestore(subjectId, list)
            updated
        }
    }

    fun getCustomQuestions(subjectId: Long, lessonName: String): List<String> {
        val key = "${subjectId}_$lessonName"
        return _customQuestions.value[key] ?: emptyList()
    }

    private fun pushCustomQuestionsToFirestore(key: String, list: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (list.isEmpty()) {
                    db.collection("custom_questions").document(key).delete()
                } else {
                    db.collection("custom_questions").document(key).set(hashMapOf("questions" to list))
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error pushing custom questions", e)
            }
        }
    }

    fun addCustomQuestion(subjectId: Long, lessonName: String, questionText: String) {
        val key = "${subjectId}_$lessonName"
        _customQuestions.update { current ->
            val updated = current.toMutableMap()
            val list = (updated[key] ?: emptyList()).toMutableList()
            if (!list.contains(questionText)) {
                list.add(questionText)
            }
            updated[key] = list
            saveCustomQuestionsToPrefs(updated)
            pushCustomQuestionsToFirestore(key, list)
            updated
        }
    }

    fun deleteCustomQuestion(subjectId: Long, lessonName: String, questionText: String) {
        val key = "${subjectId}_$lessonName"
        _customQuestions.update { current ->
            val updated = current.toMutableMap()
            val list = (updated[key] ?: emptyList()).toMutableList()
            list.remove(questionText)
            updated[key] = list
            saveCustomQuestionsToPrefs(updated)
            pushCustomQuestionsToFirestore(key, list)
            updated
        }
    }

    fun saveQuestionProgress(studentId: Long, subjectId: Long, lessonName: String, questionText: String, isCompleted: Boolean) {
        val key = "${studentId}_${subjectId}_${lessonName}_$questionText"
        _questionProgress.update { current ->
            val updated = current.toMutableMap()
            if (isCompleted) {
                updated[key] = true
            } else {
                updated.remove(key)
            }
            saveQuestionProgressToPrefs(updated)
            updated
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (isCompleted) {
                    db.collection("question_progress").document(key).set(hashMapOf("completed" to true))
                } else {
                    db.collection("question_progress").document(key).delete()
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error saving progress", e)
            }
        }
    }

    fun getQuestionProgress(studentId: Long, subjectId: Long, lessonName: String, questionText: String): Boolean {
        val key = "${studentId}_${subjectId}_${lessonName}_$questionText"
        return _questionProgress.value[key] ?: false
    }

    fun markAttendanceForDate(date: String, attendanceMap: Map<Long, String>, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val safeDate = date.replace("/", "-")
        val normalizedDate = date.replace("-", "/")
        _attendanceHistory.update { currentHistory ->
            val updated = currentHistory.toMutableMap()
            updated[normalizedDate] = attendanceMap
            updated.remove(date)
            saveAttendanceToPrefs(updated)
            updated
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (attendanceMap.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        onResult(false, "Attendance map is empty")
                    }
                    return@launch
                }
                val stringMap = attendanceMap.mapKeys { it.key.toString() }
                db.collection("attendance").document(safeDate).set(stringMap).awaitTask()
                Log.d("FIRESTORE", "Attendance successfully saved for $safeDate: $stringMap")
                withContext(Dispatchers.Main) {
                    onResult(true, "")
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error marking attendance", e)
                withContext(Dispatchers.Main) {
                    onResult(false, e.message ?: "Unknown error")
                }
            }
        }
    }

    fun deleteAttendanceForDate(date: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val safeDate = date.replace("/", "-")
        val normalizedDate = date.replace("-", "/")
        _attendanceHistory.update { currentHistory ->
            val updated = currentHistory.toMutableMap()
            updated.remove(normalizedDate)
            updated.remove(date)
            saveAttendanceToPrefs(updated)
            updated
        }
        _leaveReasons.update { currentReasons ->
            val updated = currentReasons.toMutableMap()
            updated.remove(normalizedDate)
            updated.remove(date)
            saveLeaveReasonsToPrefs(updated)
            updated
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.collection("attendance").document(safeDate).delete().awaitTask()
                withContext(Dispatchers.Main) {
                    onResult(true, "")
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error deleting attendance", e)
                withContext(Dispatchers.Main) {
                    onResult(false, e.message ?: "Unknown error")
                }
            }
        }
    }

    fun setLeaveReason(date: String, reason: String) {
        val normalizedDate = date.replace("-", "/")
        _leaveReasons.update { currentReasons ->
            val updated = currentReasons.toMutableMap()
            if (reason.isBlank()) {
                updated.remove(normalizedDate)
                updated.remove(date)
            } else {
                updated[normalizedDate] = reason
            }
            saveLeaveReasonsToPrefs(updated)
            updated
        }
    }

    fun calculateCurrentMonthAttendancePercentage(): Int {
        val history = _attendanceHistory.value
        if (history.isEmpty()) return 0

        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH) + 1

        var totalRecords = 0
        var presentCount = 0

        for ((dateStr, map) in history) {
            val cleanDate = dateStr.replace("/", "-")
            val parts = cleanDate.split("-")
            if (parts.size >= 2) {
                val dYear = parts[0].toIntOrNull()
                val dMonth = parts[1].toIntOrNull()
                if (dYear == currentYear && dMonth == currentMonth) {
                    for ((_, status) in map) {
                        if (status.equals("Leave", ignoreCase = true)) continue
                        totalRecords++
                        if (status.equals("Present", ignoreCase = true) || status.equals("P", ignoreCase = true)) {
                            presentCount++
                        }
                    }
                }
            }
        }

        if (totalRecords > 0) {
            return ((presentCount.toFloat() / totalRecords) * 100).toInt()
        }

        // If current month has 0 records, fall back to the latest month in history that has records
        val monthRecords = mutableMapOf<String, Pair<Int, Int>>()
        for ((dateStr, map) in history) {
            val cleanDate = dateStr.replace("/", "-")
            val parts = cleanDate.split("-")
            if (parts.size >= 2) {
                val yr = parts[0].padStart(4, '0')
                val mo = parts[1].padStart(2, '0')
                val ymKey = "$yr-$mo"

                var mTotal = 0
                var mPresent = 0
                for ((_, status) in map) {
                    if (status.equals("Leave", ignoreCase = true)) continue
                    mTotal++
                    if (status.equals("Present", ignoreCase = true) || status.equals("P", ignoreCase = true)) {
                        mPresent++
                    }
                }
                if (mTotal > 0) {
                    val existing = monthRecords[ymKey] ?: Pair(0, 0)
                    monthRecords[ymKey] = Pair(existing.first + mPresent, existing.second + mTotal)
                }
            }
        }

        if (monthRecords.isEmpty()) return 0

        val latestMonthKey = monthRecords.keys.maxOrNull() ?: return 0
        val (pres, tot) = monthRecords[latestMonthKey] ?: Pair(0, 0)
        if (tot == 0) return 0
        return ((pres.toFloat() / tot) * 100).toInt()
    }

    fun addStudent(
        name: String,
        studentClass: String,
        school: String,
        parentName: String,
        parentPhone: String,
        joiningDate: String,
        gender: String,
        medium: String,
        board: String,
        groupName: String,
        admissionDate: String,
        notes: String
    ) {
        val defaultFee = getClassFee(studentClass, board)
        val newStudent = StudentEntity(
            id = (_students.value.maxOfOrNull { it.id } ?: 0L) + 1L,
            name = name,
            studentClass = studentClass,
            school = school,
            parentName = parentName,
            parentPhone = parentPhone,
            joiningDate = joiningDate,
            gender = gender,
            medium = medium,
            board = board,
            groupName = groupName,
            admissionDate = admissionDate,
            monthlyFee = defaultFee,
            notes = notes
        )
        _students.update {
            val updated = it + newStudent
            saveStudentsToPrefs(updated)
            updated
        }

        // Push to online server Firebase Firestore cloud database instantly
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val studentMap = hashMapOf(
                    "id" to newStudent.id,
                    "name" to name,
                    "student_class" to studentClass,
                    "school" to school,
                    "parent_name" to parentName,
                    "parent_phone" to parentPhone,
                    "joining_date" to joiningDate,
                    "gender" to gender,
                    "medium" to medium,
                    "board" to board,
                    "group_name" to groupName,
                    "admission_date" to admissionDate,
                    "monthly_fee" to defaultFee,
                    "is_fee_paid" to 0,
                    "last_paid_month" to "2026-09",
                    "payment_history" to newStudent.paymentHistory,
                    "receipt_history" to newStudent.receiptHistory
                )
                db.collection("students").document(newStudent.id.toString()).set(studentMap).awaitTask()
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error adding student", e)
            }
        }
    }

    fun updateStudent(student: StudentEntity) {
        _students.update { list ->
            val updated = list.map { if (it.id == student.id) student else it }
            saveStudentsToPrefs(updated)
            updated
        }
        // Auto-sync update to Firebase Firestore
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val studentMap = hashMapOf(
                    "id" to student.id,
                    "name" to student.name,
                    "student_class" to student.studentClass,
                    "school" to student.school,
                    "parent_name" to student.parentName,
                    "parent_phone" to student.parentPhone,
                    "joining_date" to student.joiningDate,
                    "gender" to student.gender,
                    "medium" to student.medium,
                    "board" to student.board,
                    "group_name" to student.groupName,
                    "admission_date" to student.admissionDate,
                    "monthly_fee" to student.monthlyFee,
                    "is_fee_paid" to if (student.isFeePaid) 1 else 0,
                    "last_paid_month" to student.lastPaidMonth,
                    "payment_history" to student.paymentHistory,
                    "receipt_history" to student.receiptHistory
                )
                db.collection("students").document(student.id.toString()).set(studentMap).awaitTask()
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error updating student", e)
            }
        }
    }

    fun deleteStudent(student: StudentEntity) {
        addDeletedStudentId(student.id)
        _students.update { list ->
            val updated = list.filter { it.id != student.id }
            saveStudentsToPrefs(updated)
            updated
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                db.collection("students").document(student.id.toString()).delete()
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error deleting student", e)
            }
        }
    }

    private suspend fun pushPaymentRecordToFirestore(student: StudentEntity, monthKey: String, method: String, receiptId: String) {
        try {
            val docId = "${student.id}_$monthKey"
            val paymentMap = hashMapOf(
                "student_id" to student.id,
                "student_name" to student.name,
                "student_class" to student.studentClass,
                "board" to student.board,
                "month" to monthKey,
                "amount" to student.monthlyFee,
                "payment_method" to method,
                "receipt_id" to receiptId,
                "updated_at" to System.currentTimeMillis()
            )
            db.collection("payments").document(docId).set(paymentMap).awaitTask()
            Log.d("FIRESTORE", "Successfully saved payment record $docId to payments collection in Firestore")
        } catch (e: Exception) {
            Log.e("FIRESTORE", "Error pushing to payments collection", e)
        }
    }

    private suspend fun deletePaymentRecordFromFirestore(studentId: Long, monthKey: String) {
        try {
            val docId = "${studentId}_$monthKey"
            db.collection("payments").document(docId).delete().awaitTask()
            Log.d("FIRESTORE", "Successfully deleted payment record $docId from payments collection in Firestore")
        } catch (e: Exception) {
            Log.e("FIRESTORE", "Error deleting from payments collection", e)
        }
    }

    fun updateStudentFeeStatusForMonth(studentId: Long, monthKey: String, isPaid: Boolean, paymentMethod: String = "Cash", receiptId: String = "") {
        val finalReceiptId = if (receiptId.isNotBlank()) receiptId else String.format(Locale.US, "%05d", (10000..99999).random())

        var targetStudent: StudentEntity? = null

        _students.update { list ->
            val updated = list.map { student ->
                if (student.id == studentId) {
                    val newHistory = student.paymentHistory.toMutableMap()
                    val newReceipts = student.receiptHistory.toMutableMap()
                    if (isPaid) {
                        newHistory[monthKey] = paymentMethod
                        newReceipts[monthKey] = finalReceiptId
                    } else {
                        newHistory.remove(monthKey)
                        newReceipts.remove(monthKey)
                    }
                    val latestPaidMonth = newHistory.keys.maxOrNull() ?: monthKey
                    val updatedStudent = student.copy(
                        isFeePaid = isPaid,
                        lastPaidMonth = latestPaidMonth,
                        paymentHistory = newHistory,
                        receiptHistory = newReceipts
                    )
                    targetStudent = updatedStudent
                    updatedStudent
                } else {
                    student
                }
            }
            saveStudentsToPrefs(updated)
            updated
        }

        val studentToPush = targetStudent
        if (studentToPush != null) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val studentMap = hashMapOf(
                        "id" to studentToPush.id,
                        "name" to studentToPush.name,
                        "student_class" to studentToPush.studentClass,
                        "school" to studentToPush.school,
                        "parent_name" to studentToPush.parentName,
                        "parent_phone" to studentToPush.parentPhone,
                        "joining_date" to studentToPush.joiningDate,
                        "gender" to studentToPush.gender,
                        "medium" to studentToPush.medium,
                        "board" to studentToPush.board,
                        "group_name" to studentToPush.groupName,
                        "admission_date" to studentToPush.admissionDate,
                        "monthly_fee" to studentToPush.monthlyFee,
                        "is_fee_paid" to if (studentToPush.isFeePaid) 1 else 0,
                        "last_paid_month" to studentToPush.lastPaidMonth,
                        "payment_history" to studentToPush.paymentHistory,
                        "receipt_history" to studentToPush.receiptHistory
                    )
                    db.collection("students").document(studentToPush.id.toString()).set(studentMap).awaitTask()
                    if (isPaid) {
                        pushPaymentRecordToFirestore(studentToPush, monthKey, paymentMethod, finalReceiptId)
                    } else {
                        deletePaymentRecordFromFirestore(studentToPush.id, monthKey)
                    }
                    Log.d("FIRESTORE", "Fee status successfully saved to Firestore for student ${studentToPush.id}")
                } catch (e: Exception) {
                    Log.e("FIRESTORE", "Error updating fee", e)
                }
            }
        }
    }

    fun updateStudentFeeStatus(studentId: Long, isPaid: Boolean, paymentMethod: String = "Cash", receiptId: String = "") {
        val calendar = Calendar.getInstance()
        val monthKey = String.format(Locale.US, "%04d-%02d", calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1)
        val finalReceiptId = if (receiptId.isNotBlank()) receiptId else String.format(Locale.US, "%05d", (10000..99999).random())

        var targetStudent: StudentEntity? = null

        _students.update { list ->
            val updated = list.map { student ->
                if (student.id == studentId) {
                    val newHistory = student.paymentHistory.toMutableMap()
                    val newReceipts = student.receiptHistory.toMutableMap()
                    if (isPaid) {
                        newHistory[monthKey] = paymentMethod
                        newReceipts[monthKey] = finalReceiptId
                    } else {
                        newHistory.remove(monthKey)
                        newReceipts.remove(monthKey)
                    }
                    val updatedStudent = student.copy(
                        isFeePaid = isPaid,
                        lastPaidMonth = monthKey,
                        paymentHistory = newHistory,
                        receiptHistory = newReceipts
                    )
                    targetStudent = updatedStudent
                    updatedStudent
                } else {
                    student
                }
            }
            saveStudentsToPrefs(updated)
            updated
        }

        val studentToPush = targetStudent
        if (studentToPush != null) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val studentMap = hashMapOf(
                        "id" to studentToPush.id,
                        "name" to studentToPush.name,
                        "student_class" to studentToPush.studentClass,
                        "school" to studentToPush.school,
                        "parent_name" to studentToPush.parentName,
                        "parent_phone" to studentToPush.parentPhone,
                        "joining_date" to studentToPush.joiningDate,
                        "gender" to studentToPush.gender,
                        "medium" to studentToPush.medium,
                        "board" to studentToPush.board,
                        "group_name" to studentToPush.groupName,
                        "admission_date" to studentToPush.admissionDate,
                        "monthly_fee" to studentToPush.monthlyFee,
                        "is_fee_paid" to if (studentToPush.isFeePaid) 1 else 0,
                        "last_paid_month" to monthKey,
                        "payment_history" to studentToPush.paymentHistory,
                        "receipt_history" to studentToPush.receiptHistory
                    )
                    db.collection("students").document(studentToPush.id.toString()).set(studentMap).awaitTask()
                    if (isPaid) {
                        pushPaymentRecordToFirestore(studentToPush, monthKey, paymentMethod, finalReceiptId)
                    } else {
                        deletePaymentRecordFromFirestore(studentToPush.id, monthKey)
                    }
                    Log.d("FIRESTORE", "Fee status successfully saved to Firestore for student ${studentToPush.id}")
                } catch (e: Exception) {
                    Log.e("FIRESTORE", "Error updating fee", e)
                }
            }
        }
    }

    fun editStudentPaymentRecord(studentId: Long, monthKey: String, newMethod: String, newReceiptId: String) {
        var targetStudent: StudentEntity? = null

        _students.update { list ->
            val updated = list.map { student ->
                if (student.id == studentId) {
                    val newHistory = student.paymentHistory.toMutableMap()
                    val newReceipts = student.receiptHistory.toMutableMap()
                    newHistory[monthKey] = newMethod
                    if (newReceiptId.isNotBlank()) {
                        newReceipts[monthKey] = newReceiptId
                    }
                    val updatedStudent = student.copy(paymentHistory = newHistory, receiptHistory = newReceipts)
                    targetStudent = updatedStudent
                    updatedStudent
                } else {
                    student
                }
            }
            saveStudentsToPrefs(updated)
            updated
        }

        val studentToPush = targetStudent
        if (studentToPush != null) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val studentMap = hashMapOf(
                        "id" to studentToPush.id,
                        "name" to studentToPush.name,
                        "student_class" to studentToPush.studentClass,
                        "school" to studentToPush.school,
                        "parent_name" to studentToPush.parentName,
                        "parent_phone" to studentToPush.parentPhone,
                        "joining_date" to studentToPush.joiningDate,
                        "gender" to studentToPush.gender,
                        "medium" to studentToPush.medium,
                        "board" to studentToPush.board,
                        "group_name" to studentToPush.groupName,
                        "admission_date" to studentToPush.admissionDate,
                        "monthly_fee" to studentToPush.monthlyFee,
                        "is_fee_paid" to if (studentToPush.isFeePaid) 1 else 0,
                        "last_paid_month" to studentToPush.lastPaidMonth,
                        "payment_history" to studentToPush.paymentHistory,
                        "receipt_history" to studentToPush.receiptHistory
                    )
                    db.collection("students").document(studentToPush.id.toString()).set(studentMap).awaitTask()
                    pushPaymentRecordToFirestore(studentToPush, monthKey, newMethod, newReceiptId)
                    Log.d("FIRESTORE", "Edited payment record saved to Firestore for student ${studentToPush.id}")
                } catch (e: Exception) {
                    Log.e("FIRESTORE", "Error editing payment record", e)
                }
            }
        }
    }

    fun deleteStudentPaymentRecord(studentId: Long, monthKey: String) {
        var targetStudent: StudentEntity? = null

        _students.update { list ->
            val updated = list.map { student ->
                if (student.id == studentId) {
                    val newHistory = student.paymentHistory.toMutableMap()
                    val newReceipts = student.receiptHistory.toMutableMap()
                    newHistory.remove(monthKey)
                    newReceipts.remove(monthKey)

                    val latestRemaining = newHistory.keys.maxOrNull() ?: ""
                    val isPaidNow = latestRemaining.isNotBlank() && latestRemaining == monthKey

                    val updatedStudent = student.copy(
                        isFeePaid = isPaidNow,
                        lastPaidMonth = latestRemaining,
                        paymentHistory = newHistory,
                        receiptHistory = newReceipts
                    )
                    targetStudent = updatedStudent
                    updatedStudent
                } else {
                    student
                }
            }
            saveStudentsToPrefs(updated)
            updated
        }

        val studentToPush = targetStudent
        if (studentToPush != null) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val studentMap = hashMapOf(
                        "id" to studentToPush.id,
                        "name" to studentToPush.name,
                        "student_class" to studentToPush.studentClass,
                        "school" to studentToPush.school,
                        "parent_name" to studentToPush.parentName,
                        "parent_phone" to studentToPush.parentPhone,
                        "joining_date" to studentToPush.joiningDate,
                        "gender" to studentToPush.gender,
                        "medium" to studentToPush.medium,
                        "board" to studentToPush.board,
                        "group_name" to studentToPush.groupName,
                        "admission_date" to studentToPush.admissionDate,
                        "monthly_fee" to studentToPush.monthlyFee,
                        "is_fee_paid" to if (studentToPush.isFeePaid) 1 else 0,
                        "last_paid_month" to studentToPush.lastPaidMonth,
                        "payment_history" to studentToPush.paymentHistory,
                        "receipt_history" to studentToPush.receiptHistory
                    )
                    db.collection("students").document(studentToPush.id.toString()).set(studentMap).awaitTask()
                    deletePaymentRecordFromFirestore(studentToPush.id, monthKey)
                    Log.d("FIRESTORE", "Deleted payment record saved to Firestore for student ${studentToPush.id}")
                } catch (e: Exception) {
                    Log.e("FIRESTORE", "Error deleting payment record", e)
                }
            }
        }
    }

    fun addSubject(name: String, classLevel: String, board: String, groupName: String) {
        val newSubject = SubjectEntity(
            id = (_subjects.value.maxOfOrNull { it.id } ?: 0L) + 1L,
            name = name,
            classLevel = classLevel,
            board = board,
            groupName = groupName
        )
        _subjects.update {
            val updated = it + newSubject
            saveSubjectsToPrefs(updated)
            updated
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val docKey = getSubjectDocKey(board, classLevel, groupName, name)
                val subjMap = hashMapOf(
                    "id" to newSubject.id,
                    "name" to name,
                    "class_level" to classLevel,
                    "board" to board,
                    "group_name" to groupName,
                    "lessons" to emptyList<String>()
                )
                db.collection("subjects").document(docKey).set(subjMap)

                if (classLevel.contains("11th") || classLevel.contains("12th")) {
                    val key = "${board}_${classLevel.replace(" ", "_")}"
                    val groups = getCustomGroups(board, classLevel)
                    val groupSubjectsMap = mutableMapOf<String, List<String>>()
                    for (gName in groups) {
                        val subs = subjects.value
                            .filter { it.board.equals(board, true) && it.classLevel.equals(classLevel, true) && it.groupName.equals(gName, true) }
                            .map { it.name }
                        groupSubjectsMap[gName] = subs
                    }
                    db.collection("custom_groups").document(key).set(
                        hashMapOf(
                            "groups" to groups,
                            "group_users" to groupSubjectsMap
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error adding subject", e)
            }
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        val board = subject.board
        val classLevel = subject.classLevel
        val groupName = subject.groupName
        val name = subject.name

        _subjects.update { list ->
            val updated = list.filter { it.id != subject.id }
            saveSubjectsToPrefs(updated)
            updated
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val docKey = getSubjectDocKey(board, classLevel, groupName, name)
                db.collection("subjects").document(docKey).delete()

                if (classLevel.contains("11th") || classLevel.contains("12th")) {
                    val key = "${board}_${classLevel.replace(" ", "_")}"
                    val groups = getCustomGroups(board, classLevel)
                    val groupSubjectsMap = mutableMapOf<String, List<String>>()
                    for (gName in groups) {
                        val subs = subjects.value
                            .filter { it.board.equals(board, true) && it.classLevel.equals(classLevel, true) && it.groupName.equals(gName, true) }
                            .map { it.name }
                        groupSubjectsMap[gName] = subs
                    }
                    db.collection("custom_groups").document(key).set(
                        hashMapOf(
                            "groups" to groups,
                            "group_subjects" to groupSubjectsMap
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e("FIRESTORE", "Error deleting subject", e)
            }
        }
    }

    fun addLesson(subjectId: Long, title: String) {}
    fun markAttendance(studentId: Long, date: String, status: String) {}
    fun updateQuestionProgress(studentId: Long, lessonId: Long, m2: Boolean, m3: Boolean, m5: Boolean) {}

    fun addDailyRecord(date: String, summary: String, homework: String) {
        val newRecord = DailyClassRecordEntity(
            id = (_dailyRecords.value.maxOfOrNull { it.id } ?: 0L) + 1L,
            date = date,
            summary = summary,
            homework = homework
        )
        _dailyRecords.update { listOf(newRecord) + it }
    }

    fun syncAllStudentsToServer(onResult: (Int, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            var syncedCount = 0
            val list = _students.value
            pushSettingsToFirestore()

            for (s in list) {
                try {
                    val studentMap = hashMapOf(
                        "id" to s.id,
                        "name" to s.name,
                        "student_class" to s.studentClass,
                        "school" to s.school,
                        "parent_name" to s.parentName,
                        "parent_phone" to s.parentPhone,
                        "joining_date" to s.joiningDate,
                        "gender" to s.gender,
                        "medium" to s.medium,
                        "board" to s.board,
                        "group_name" to s.groupName,
                        "admission_date" to s.admissionDate,
                        "monthly_fee" to s.monthlyFee,
                        "is_fee_paid" to if (s.isFeePaid) 1 else 0,
                        "last_paid_month" to s.lastPaidMonth,
                        "payment_history" to s.paymentHistory,
                        "receipt_history" to s.receiptHistory
                    )
                    db.collection("students").document(s.id.toString()).set(studentMap).awaitTask()

                    // Also sync every payment history entry to top-level "payments" collection
                    for ((mKey, method) in s.paymentHistory) {
                        val rId = s.receiptHistory[mKey] ?: ""
                        pushPaymentRecordToFirestore(s, mKey, method, rId)
                    }

                    syncedCount++
                } catch (e: Exception) {
                    Log.e("FIRESTORE", "Error syncing student ${s.id} to cloud", e)
                }
            }
            withContext(Dispatchers.Main) {
                onResult(syncedCount, "Successfully synced $syncedCount students & fee records to Firebase Firestore!")
            }
        }
    }
}
