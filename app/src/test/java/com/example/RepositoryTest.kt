package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyRepository
import com.example.domain.AcademyActions
import com.example.domain.AcademySimulationEngine
import com.example.domain.StarterAcademy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryTest {
    @Test fun `a saved academy loads back identical, alumni and briefings included`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AcademyDatabase::class.java)
            .allowMainThreadQueries().build()
        val repo = AcademyRepository(db.dao())
        var s = StarterAcademy.create(5)
        var last: com.example.domain.model.WeeklyReport? = null
        repeat(26) {
            if (s.academy.pendingDilemmaId != null) s = (AcademyActions.resolveDilemma(s, 0) as? AcademyActions.Outcome.Ok)?.state ?: s
            val r = AcademySimulationEngine.resolveWeek(s)
            s = r.state; last = r.report
            repo.save(s, r.report)
        }
        val loaded = repo.loadOrCreate()
        assertEquals(s.academy, loaded.academy)
        assertEquals(s.curriculum, loaded.curriculum)
        assertEquals(s.cadets.sortedBy { it.id }, loaded.cadets.sortedBy { it.id })
        assertEquals(s.alumni.toSet(), loaded.alumni.toSet())
        assertEquals(last, repo.recentReports().first())
        db.close()
    }
}
