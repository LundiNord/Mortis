public class Main {
    public static void main(String[] args) {
        for(Co c:Co.values()){
            if(c.f(2)==4){
                System.out.println("MARK1");
            }
        }
    }
}
enum Co{A{int f(int x){
            System.out.println("MARK2");
            return x+2;
    }},M{int f(int x){
            System.out.println("MARK3");
            return x*2;
    }}; abstract int f(int x);}
