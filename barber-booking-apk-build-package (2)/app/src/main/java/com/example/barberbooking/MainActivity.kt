var phone by remember { mutableStateOf("") }
var pin by remember { mutableStateOf("") }

var token by remember {
    mutableStateOf(TokenVault.read(context))
}

var userRole by remember {
    mutableStateOf(TokenVault.readRole(context))
}

var message by remember { mutableStateOf("") }
