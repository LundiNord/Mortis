public class Main {
    static void app(StringBuilder s){
        s.append("b");
    }
    public static void main(String[] args) {
        StringBuilder s=new StringBuilder("a");
        app(s);
        if(s.toString().equals("ab")){
            System.out.println("MARK1");
        }
        if(s.length()==2){
            System.out.println("MARK2");
        }
    }
}
