public class Main {
    public static void main(String[] args) {
        if(args.length==0){
            System.out.println("MARK1");
            return;
        }
        System.out.println("MARK2");
        if(args[0].equals("a")){
            System.out.println("MARK3");
        }
    }
}
