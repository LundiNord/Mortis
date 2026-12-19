public class Main {
    public static void main(String[] args) {
        java.util.Stack<Integer> s=new java.util.Stack<>();
        s.push(1);
        s.push(2);
        if(s.pop()==2){
            System.out.println("MARK1");
        }
        if(s.peek()==1){
            System.out.println("MARK2");
        }
        if(!s.isEmpty()){
            System.out.println("MARK3");
        }
    }
}
