public class Main {
    static int n;
    public static void main(String[] args) {
        new I3();
        if(n==111){
            System.out.println("MARK1");
        }
    }
}
class I1{I1(){Main.n+=1;}}
class I2 extends I1{I2(){Main.n+=10;}}
class I3 extends I2{I3(){Main.n+=100;}}
