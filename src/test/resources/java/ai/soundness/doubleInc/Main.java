public class Main {
    public static void main(String[] args) {
        int i=0;
        i=i++ + ++i;
        if(i==2){
            System.out.println("MARK1");
        }
        i+=i++;
        if(i==4){
            System.out.println("MARK2");
        }
    }
}
