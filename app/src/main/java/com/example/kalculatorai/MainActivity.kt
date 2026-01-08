package com.example.kalculatorai

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.kalculatorai.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.container, MainFragment()) // R.id.container должен быть в activity_main.xml
                .commit()
        }
    }
}