package com.swe307.project.controller;

import com.swe307.project.model.Emp;
import com.swe307.project.repository.EmpRepository;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.InputStreamResource;
import java.io.InputStream;
import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

@Controller
public class MainController {

    @Autowired
    private EmpRepository empRepository;

    private SparkSession spark;

    @PostConstruct
    public void initSpark() {
        // Spark Oturumu - Java 17 Uyumlu Ayarlarla
        this.spark = SparkSession.builder()
                .appName("WebCalculator")
                .master("local[*]")
                .config("spark.cassandra.connection.host", "127.0.0.1")
                .config("spark.driver.bindAddress", "127.0.0.1")
                .config("spark.driver.extraJavaOptions", "--add-opens=java.base/java.nio=ALL-UNNAMED --add-opens=java.base/sun.nio.ch=ALL-UNNAMED --add-opens=java.base/java.lang=ALL-UNNAMED")
                .getOrCreate();
    }

    @GetMapping("/")
    public String index(Model model) {
        // 1. MySQL'den tüm çalışanları çek
        List<Emp> employees = empRepository.findAll();

        // 2. Cassandra'daki tabloyu yükle
        Dataset<Row> expenseDf = spark.read()
                .format("org.apache.spark.sql.cassandra")
                .options(java.util.Map.of("table", "expenses", "keyspace", "swe307"))
                .load();

        // 3. OPTİMİZASYON: Herkesi tek tek sormak yerine, tek seferde gruplayıp çekiyoruz!
        // SQL Karşılığı: SELECT user_id, SUM(payment) FROM expenses GROUP BY user_id
        List<Row> rows = expenseDf.groupBy("user_id")
                                  .sum("payment")
                                  .collectAsList();

        // 4. Sonuçları Java Map yapısına çevirelim (Hızlı erişim için)
        // Map Yapısı: { 7499 -> 450.50, 7900 -> 120.00, ... }
        Map<Integer, Double> expenseMap = new HashMap<>();
        
        for (Row r : rows) {
            if (r.get(0) != null && r.get(1) != null) {
                int userId = r.getInt(0);
                double total = r.getDouble(1); // sum(payment)
                expenseMap.put(userId, total);
            }
        }

        // 5. Çalışanların toplam harcamalarını Map'ten bulup yazalım
        for (Emp emp : employees) {
            Double total = expenseMap.get(emp.getEmpno());
            if (total != null) {
                // Virgülden sonra 2 hane yuvarlama
                emp.setTotalExpense(Math.round(total * 100.0) / 100.0);
            } else {
                emp.setTotalExpense(0.0);
            }
        }

        model.addAttribute("employees", employees);
        return "index";
    }

    // --- Resim Servisi ---
    @GetMapping("/image/{filename}")
    public ResponseEntity<InputStreamResource> getImage(@PathVariable String filename) {
        try {
            Configuration conf = new Configuration();
            conf.set("fs.defaultFS", "hdfs://localhost:9000");
            FileSystem fs = FileSystem.get(conf);
            Path hdfsPath = new Path("/user/hadoop/images/" + filename); 
            
            if (!fs.exists(hdfsPath)) {
                return ResponseEntity.notFound().build();
            }
            InputStream inputStream = fs.open(hdfsPath);
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .body(new InputStreamResource(inputStream));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}