package rx;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class FifthTest {
 @Test void location(){assertEquals(0,Rules.similarity("East gateway connection offline","West gateway connection offline"));}
 @Test void codes(){assertEquals(0,Rules.similarity("gateway error 501","gateway error 502"));}
 @Test void intent(){assertEquals(0,Rules.similarity("printer jam","printer jam training"));}
 @Test void bilingual(){assertEquals(1,Rules.similarity("wifi kaam nahi kar raha hai","wireless offline"));}
 @Test void synonym(){assertEquals(1,Rules.similarity("mail unavailable","email down"));}
 @Test void negation(){assertEquals(0,Rules.similarity("gateway offline","gateway not offline"));}
 @Test void empty(){assertEquals(0,Rules.similarity("",""));}
}
