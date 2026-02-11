package com.example.personalnotes

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.personalnotes.databinding.ActivityMainBinding
import com.example.personalnotes.fragments.WelcomeFragment

class MainActivity : AppCompatActivity() {
    private lateinit var mBinding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mBinding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, WelcomeFragment())
                .commit()
        }
    }
}
