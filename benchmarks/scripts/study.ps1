javac -cp backend/target/classes -d backend/target/test-classes benchmarks/scripts/CorrelationStudy.java
if($LASTEXITCODE -eq 0){java -Xmx96m -cp "backend/target/classes;backend/target/test-classes" rx.CorrelationStudy}
