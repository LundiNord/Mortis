public class Main {
    public static void main(String[] args) {
        Object o="abc";
        if(args.length>0){
            o=3;
        }
        if(o instanceof String t&&t.length()==3){
            System.out.println("MARK1");
        }
        if(o instanceof Integer i&&i==3){
            System.out.println("MARK2");
        }
    }
}
