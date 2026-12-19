public class Main {
    static int flag;
    public static void main(String[] args) {
        new C();
        if(flag==1){
            System.out.println("MARK1");
        }
    }
}
class C{C(){Main.flag=1;}}
